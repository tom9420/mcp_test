# 钱包与流水领域地图

- 基线：`main` = `cc40a74e165be5c3485e130d9f6086d5aaea48fc`，加上本任务后台钱包配置、调账与异常队列。
- 逻辑库表以 `sql/mysql/V3__wallet_logical.sql`、`V4__wallet_preference.sql` 为准。`reason` 列在当前 V3 中已存在；已有库可用 `V5__wallet_idempotent_reason.sql` 追加。
- 当前资金写路径读写 `wallet_account`、`wallet_preference`、`wallet_idempotent`、`wallet_ledger`。只读查询另读 `vendor_tx_order`、`game_settle_order`，游戏名另读 `config_db.game_catalog`。
- 用户银行卡绑定资料在 `user_db` 的 `user_bank_card` 与 `user_bank_card_replace`，不写入 `wallet_xx`。
- 后台钱包配置、调账单、异常队列在 `config_db`，见 `sql/mysql/V13__wallet_admin.sql`。本任务不新建 `wallet_xx` 表。

---

## 1. 存储位置

每个用户的钱包数据只落在一个逻辑库：

- 分片：`Long.hashCode(user_id) & 63`
- 库名：`wallet_00` … `wallet_63`
- 运行时 SQL 表名改写为 `wallet_xx.table`

同一用户的 GC 行、SC 行、偏好、幂等单、流水必须在同一 `wallet_xx`。

---

## 2. 当前业务使用的表

### 2.1 `wallet_account`

Locked SC 存在本表 SC 行的 `frozen` 列，没有单独的 hold 余额表。`REDEEM_HOLD` 与 `ADMIN_HOLD` 共用这一列，但释放按 `biz_type` 隔离：Redeem 释放只认 `REDEEM_HOLD`，人工解冻只认 `ADMIN_HOLD`。后台内部冻结金额就是当前 SC `frozen` 合计，提现锁定与人工冻结加在一起，不拆列。

| 列 | 类型 | 约束 |
|---|---|---|
| `user_id` | `BIGINT NOT NULL` | 联合主键 |
| `currency` | `VARCHAR(16) NOT NULL` | 联合主键。当前代码使用 `GC`、`SC` |
| `available` | `BIGINT NOT NULL DEFAULT 0` | 可用余额，最小单位 |
| `frozen` | `BIGINT NOT NULL DEFAULT 0` | 冻结余额，最小单位。SC 行即 Locked SC |
| `version` | `BIGINT NOT NULL DEFAULT 0` | 每次成功资金更新加 1 |
| `status` | `TINYINT NOT NULL DEFAULT 1` | 资金写路径要求等于 `1` |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 / 约束 | 定义 |
|---|---|
| `PRIMARY KEY` | `(user_id, currency)` |
| `CHECK chk_wallet_non_negative` | `available >= 0 AND frozen >= 0` |

无额外二级索引。热路径按主键定位。资金写路径对账户行 `SELECT ... FOR UPDATE`。

开户对每个用户插入 GC、SC 两行，初始 `available=0`、`frozen=0`、`status=1`。使用 `INSERT ... ON DUPLICATE KEY UPDATE user_id = user_id`，已存在则不改余额。

### 2.2 `wallet_preference`

| 列 | 类型 | 约束 |
|---|---|---|
| `user_id` | `BIGINT NOT NULL` | 主键 |
| `current_currency` | `VARCHAR(16) NOT NULL DEFAULT 'GC'` | 当前展示币种 |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(user_id)` |

切币种只更新 `current_currency` 与 `updated_at`，不改任何余额。

### 2.3 `wallet_idempotent`

幂等单，同时承担 hold / release 记录。没有独立的 `wallet_hold` 表。

| 列 | 类型 | 说明 |
|---|---|---|
| `id` | `BIGINT NOT NULL` | 主键。hold 成功后，该 `id` 即对外 `hold_id` |
| `user_id` | `BIGINT NOT NULL` | |
| `idem_key` | `VARCHAR(128) NOT NULL` | 幂等键 |
| `biz_type` | `VARCHAR(32) NOT NULL` | 当前写入 `CREDIT` / `DEBIT` / `REDEEM_HOLD` / `REDEEM_RELEASE` / `MANUAL_ADJUST` / `ADMIN_HOLD` / `ADMIN_RELEASE` |
| `biz_id` | `VARCHAR(64) NOT NULL` | 见第 5 节 `source_id` 与 release 行为 |
| `currency` | `VARCHAR(16) NOT NULL` | |
| `amount` | `BIGINT NOT NULL` | 最小单位，允许 0 |
| `direction` | `TINYINT NOT NULL` | 1 入账 2 扣款 3 冻结 4 解冻 5 零元结算。当前四条资金接口写入 1–4，零元仍写原方向，不写 5 |
| `status` | `TINYINT NOT NULL` | 1 处理中 2 成功 3 失败。当前成功路径先插 1 再更新为 2 |
| `ledger_id` | `BIGINT NULL` | 非零成功后回填；零元保持空 |
| `result_code` | `VARCHAR(32) NULL` | 非 release：成功后写 `OK`。release：写入对应 `hold_id` 的十进制字符串 |
| `reason` | `VARCHAR(64) NULL` | 释放原因，以及人工调账原因。内部 credit / debit / hold 保持 `NULL`。 |
| `available_after` | `BIGINT NULL` | 成功后的可用余额，最小单位 |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 / 约束 | 定义 |
|---|---|
| `PRIMARY KEY` | `(id)` |
| `UNIQUE KEY uk_user_idem` | `(user_id, idem_key)` |
| `UNIQUE KEY uk_biz` | `(biz_type, biz_id)` |
| `KEY idx_user_created` | `(user_id, created_at)` |
| `CHECK chk_idem_amount` | `amount >= 0` |

按 `(user_id, idem_key)` 读取是普通 `SELECT`，没有 `FOR UPDATE`。按 `id` 读取 hold 行也是普通 `SELECT`。

已释放金额汇总：

```sql
SELECT COALESCE(SUM(amount), 0)
FROM wallet_idempotent
WHERE user_id = ? AND direction = ? AND status = ? AND result_code = ? AND biz_type = ?
```

release 行的 `result_code` 保存 `hold_id`。汇总按用户、方向 4、成功状态、hold_id 与释放业务类型统计，避免把 Redeem 释放计入人工 hold，也避免把人工释放计入 Redeem hold。

### 2.4 `wallet_ledger`

| 列 | 类型 | 说明 |
|---|---|---|
| `ledger_id` | `BIGINT NOT NULL` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `currency` | `VARCHAR(16) NOT NULL` | |
| `biz_type` | `VARCHAR(32) NOT NULL` | 与幂等单相同的业务类型名 |
| `biz_id` | `VARCHAR(64) NOT NULL` | 与对应幂等单 `biz_id` 相同 |
| `direction` | `TINYINT NOT NULL` | 与幂等单方向码相同 |
| `amount` | `BIGINT NOT NULL` | 最小单位 |
| `available_after` | `BIGINT NOT NULL` | |
| `frozen_after` | `BIGINT NOT NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |

| 索引 / 约束 | 定义 |
|---|---|
| `PRIMARY KEY` | `(ledger_id)` |
| `UNIQUE KEY uk_biz` | `(biz_type, biz_id)` |
| `KEY idx_user_created` | `(user_id, created_at)` |
| `CHECK chk_ledger_amount` | `amount >= 0` |

`wallet_ledger` 没有 `reason` 列，也没有名为 `source_id` 的列。

零金额成功不插入本表。

---

## 3. 已建但当前资金代码未使用的 `wallet_xx` 表

下列表由 `V3__wallet_logical.sql` 建在每个 `wallet_xx` 中。当前开户、摘要、切币种、四条内部资金接口都不读写它们。列出是为了避免把“表已存在”写成“业务已实现”。

| 表 | 主键 / 唯一键 / 主要索引 |
|---|---|
| `wallet_outbox` | `PRIMARY KEY (id, created_at)`；`UNIQUE KEY uk_biz_event (biz_id, event_type, created_at)`；`KEY idx_created_at (created_at)`；按天 RANGE 分区 |
| `wallet_recon_diff` | `PRIMARY KEY (id)`；`UNIQUE KEY uk_date_user_ccy (recon_date, user_id, currency)` |
| `vendor_session` | `PRIMARY KEY (session_id)`；`KEY idx_user_created (user_id, created_at)`；`KEY idx_expire_at (expire_at)` |
| `vendor_tx_order` | `PRIMARY KEY (tx_order_id)`；`UNIQUE KEY uk_vendor_tx (vendor_code, vendor_tx_id)`；`UNIQUE KEY uk_cancel_ref (vendor_code, ref_vendor_tx_id, action)`；`KEY idx_user_created (user_id, created_at)`；`KEY idx_round_action (vendor_code, vendor_round_id, action)` |
| `game_settle_order` | `PRIMARY KEY (settle_id)`；`UNIQUE KEY uk_tx_order (tx_order_id)`；`KEY idx_round_type (vendor_round_id, settle_type)`；`KEY idx_user_created (user_id, created_at)` |
| `activity_progress` | `PRIMARY KEY (user_id, campaign_id)` |
| `activity_reward_order` | `PRIMARY KEY (reward_id)`；`UNIQUE KEY uk_campaign_user_seq (campaign_id, user_id, reward_seq)`；`KEY idx_user_created (user_id, created_at)` |
| `mq_consume_log` | `PRIMARY KEY (id)`；`UNIQUE KEY uk_group_topic_key (consumer_group, topic, msg_key)`；`KEY idx_created (created_at)` |

无缝钱包、出站事件投递、对账作业当前未实现。

---

## 4. 已实现的钱包 API

钱包摘要与切币种的 JSON 字段目前是驼峰：`gcBalance`、`scBalance`、`lockedScBalance`、`currentCurrency`、`kycStatus`。内部资金接口使用蛇形字段。

### 4.1 开户、摘要、切币种

#### `POST /internal/wallet/open`

- 鉴权：`X-Internal-Token`
- 请求：`userId`（驼峰）
- 成功返回摘要。GC / SC / Locked SC 为 0，当前币种为 GC。
- 可重复调用；已存在账户不重置余额。

#### `GET /api/wallet/summary`

- 鉴权：C 端 Header + Bearer Token
- 不自动开户。账户不存在时当前返回 500，`code = WALLET_SUMMARY_FAILED`，失败响应不带零余额。资金四条接口在账户不存在时才返回 404。
- `kycStatus` 当前固定返回 `NONE`。KYC 模块未实现。
- 本接口仍返回 `lockedScBalance`。个人中心 `GET /api/user/profile/summary` 只读可用 GC/SC，不返回锁定 SC。

#### `GET /admin/user/internal-freeze`

- 鉴权：后台 JWT + `internal_freeze.view`
- 必须带 `userId`。按该用户设置分片上下文后只读该 `wallet_xx.wallet_idempotent`。
- 明细来自 `direction` 为 3 或 4 且 `status=2` 的记录。当前类型是 `REDEEM_HOLD` / `REDEEM_RELEASE`。
- 分页在 SQL 层完成：`COUNT` 后 `LIMIT #{limit} OFFSET #{offset}`。禁止先查出时间窗全量再在内存切片。`status` 过滤按 hold 剩余未释放金额解释，同样在 SQL 中完成。
- `internalFreeze` 只读当前 SC `frozen`，格式化为两位小数。本接口不调用 hold/release。

#### `POST /api/wallet/switch-currency`

- 鉴权：C 端 Header + Bearer Token
- 请求：`currency`，只接受 `GC` / `SC`
- 只改展示币种。若发现余额变化，返回错误。

#### `GET /api/wallet/transactions`

- 鉴权：C 端 Header + Bearer Token。用户只从 Token 取。
- 默认最近 30 天，最大 90 天，UTC+0。`page` 从 1 起，`pageSize` 默认 20、上限 50。
- 成功 `data.list[]`：`ledgerId`、`currency`、`type`、`direction`、`amount`、`balanceBefore`、`balanceAfter`、`status`、`createdAt`、`bizId`。
- 不返回幂等键、`frozenAfter`、Locked SC。零金额成功不写流水，因此不出现在列表。
- 账户不存在或读取失败：500，`WALLET_SUMMARY_FAILED`，不自动开户。

### 4.2 四条内部资金接口

全部需要 `X-Internal-Token`。C 端用户 Token 不能调用。路径先规范化，再匹配 `/api/internal`。

金额入参类型为 `BigDecimal`。GC 必须是整数，SC 最多两位小数，且不得为负。允许 0。

#### `POST /api/internal/wallet/credit` 入账

请求：

| 字段 | 必填 | 说明 |
|---|---|---|
| `user_id` | 是 | 正数，用于分片 |
| `currency` | 是 | `GC` 或 `SC` |
| `amount` | 是 | `BigDecimal`，允许 0 |
| `source_id` | 是 | 最长 64。写入幂等单与流水的 `biz_id` |
| `idempotency_key` | 是 | 最长 128 |

成功 `data`：`ledger_id`、`balance_after`。零元成功时 `ledger_id` 为空。

`biz_type = CREDIT`，`direction = 1`。

#### `POST /api/internal/wallet/debit` 扣减

请求字段与入账相同。成功 `data` 同样是 `ledger_id`、`balance_after`。

扣的是可用余额。可用余额不足返回 409，`INSUFFICIENT_BALANCE`，余额不变。

`biz_type = DEBIT`，`direction = 2`。

#### `POST /api/internal/wallet/hold` 冻结 SC

请求：

| 字段 | 必填 | 说明 |
|---|---|---|
| `user_id` | 是 | 正数 |
| `amount` | 是 | SC 金额，允许 0 |
| `redeem_order_id` | 是 | 最长 64 |

成功 `data`：`hold_id`、`locked_sc_balance`。

当前实现固定币种为 SC，不接收 `currency` 或 `idempotency_key`。幂等键由服务端生成：`redeem_order_id + ":hold"`。`biz_id = redeem_order_id`，`biz_type = REDEEM_HOLD`，`direction = 3`。

成功后：可用 SC 减少，`frozen` 增加，两者之和不变。`hold_id` 等于该次幂等单 `id`。

#### `POST /api/internal/wallet/release` 释放 Locked SC

请求：

| 字段 | 必填 | 说明 |
|---|---|---|
| `user_id` | 是 | 正数，用于分片。需求清单原文未列该字段，当前实现需要它做路由 |
| `hold_id` | 是 | 对应 hold 幂等单 `id` |
| `amount` | 是 | SC 金额，允许 0；允许小于该 hold 剩余锁定金额 |
| `reason` | 是 | 最长 64。写入 `wallet_idempotent.reason` |
| `idempotency_key` | 是 | 最长 128。缺键拒绝，不释放 |

成功 `data`：`sc_balance`、`locked_sc_balance`。

`biz_type = REDEEM_RELEASE`，`direction = 4`。release 行的 `biz_id` 写入该幂等行自己的 `id` 字符串，以便同一 hold 多次部分释放时不撞 `(biz_type, biz_id)`。`result_code` 写入 `hold_id`。

内部 hold / release 继续只服务 Redeem，不接收人工冻结。

### 4.3 后台人工调账

`POST /api/admin/wallet/adjust` 由 `game-boot-api` 编排：先在 `config_db` 用 Header `Idempotency-Key` 插入或读出同一 `adjust_id`，再进程内调用 `WalletFundsService`。资金幂等键为 `ADJUST:{adjust_id}`。禁止直接更新 `wallet_account`。

- 加款 / 扣款：`biz_type = MANUAL_ADJUST`，接受 `GC` 与 `SC`。
- 冻结：只接受 `SC`，`biz_type = ADMIN_HOLD`，`biz_id` 为 `adjust_id` 字符串。hold 记录仍是成功的 `wallet_idempotent` 行。
- 解冻：只接受 `SC`，必须带对应 `holdId`，`biz_type = ADMIN_RELEASE`。指向 `REDEEM_HOLD` 时拒绝，Redeem Locked SC 不变。
- 账户不存在 404，不自动开户。扣减或冻结后不得为负。

---

## 5. 冻结的业务规则

### 5.1 零金额不写流水

金额最小单位为 0 时：

- 不更新 `wallet_account` 余额
- 不插入 `wallet_ledger`
- 仍插入并完成幂等成功记录
- 入账 / 扣减响应中 `ledger_id` 为空

`MysqlWalletFundsTest.creditWritesLedgerAndZeroAmountDoesNot` 覆盖该行为。

### 5.2 账户不存在返回 404

四条资金接口在账户行不存在时返回 404，`WALLET_ACCOUNT_NOT_FOUND`，不自动开户，不插账户行。

`MysqlWalletFundsTest.unopenedWalletDoesNotInsertAccount` 覆盖该行为。

摘要接口同样不自动开户。

### 5.3 部分释放必须带显式幂等键

- 允许对同一 `hold_id` 多次释放，只要累计释放额不超过该 hold 原金额。
- 超额释放返回 409，`RELEASE_EXCEEDS_HOLD`，余额不变。
- hold 不存在、不属于该用户、类型不是成功的对应 hold：404，`HOLD_NOT_FOUND`。Redeem 释放只认 `REDEEM_HOLD`；人工解冻只认 `ADMIN_HOLD`。
- `reason` 为空拒绝。
- `idempotency_key` 为空拒绝。
- 同一释放幂等键重试：若用户、金额、方向、业务类型、hold 身份与首次一致，返回第一次结果，不重复解冻。
- 同一释放幂等键用到另一个 hold：409，`IDEMPOTENCY_CONFLICT`。

### 5.4 唯一键 `(user_id, idem_key)` 与 `(biz_type, biz_id)`

- 同一用户同一幂等键只能有一条幂等单。
- 同一 `biz_type` 下同一 `biz_id` 只能有一条幂等单，流水表也有同样的 `(biz_type, biz_id)` 唯一键。
- 入账 / 扣减的 `biz_id` 来自 `source_id`。因此同一 `source_id` 换一个新的 `idempotency_key` 再入账，会撞 `uk_biz`，返回冲突，余额保持第一次结果。
- hold 的 `biz_id` 来自 `redeem_order_id`。
- 同一幂等键但币种、金额、方向、业务类型、`biz_id`（入账/扣减即 `source_id`）或 hold 身份与首次不一致：409，不改余额。
- 幂等单仍为处理中：409。
- 唯一键冲突后的回读是普通 `SELECT`，不对 `wallet_idempotent` 加 `FOR UPDATE`。
- `(biz_type, biz_id)` 的唯一范围是单个 `wallet_xx` 库内，不是跨 64 库的全局约束。

### 5.5 其他已落地资金规则

- 账户 `status` 不是 1：409，`WALLET_ACCOUNT_STATUS_INVALID`，余额不变。
- 资金更新使用条件 SQL：扣减与冻结要求 `available >= amount`，释放要求 `frozen >= amount`。
- 非零成功必须能对上一条流水。
- 流水 `(biz_type, biz_id)` 冲突时整笔事务回滚，余额与本次幂等插入一并撤销。
- GC 与 SC 分账户，互不兑换。

---

## 6. PR #5 之后的 `source_id` 与 `reason`

只记录当前实现，不补未建字段。

| 接口字段 / 列 | 当前行为 |
|---|---|
| 请求字段 `source_id` | 仅 credit / debit 接收。必填。 |
| 表列 `source_id` | 不存在。 |
| `wallet_idempotent.biz_id` | credit / debit 写入 `source_id`；Redeem hold 写入 `redeem_order_id`；人工加款 / 扣款 / 冻结写入 `adjust_id`；release 与人工解冻写入本行 `id`。 |
| `wallet_ledger.biz_id` | 与对应幂等单 `biz_id` 相同。因此 credit / debit 的流水可通过 `biz_id` 追溯到 `source_id`。 |
| 请求字段 `reason` | 内部 release 与后台调账接收。必填，最长 64。 |
| `wallet_idempotent.reason` | 内部 release 与人工调账写入。内部 credit / debit / hold 保持 `NULL`。 |
| `wallet_ledger.reason` | 不存在。流水不能直接读到释放原因，需要用幂等单或 `hold_id` 回查。 |

零元入账测试会断言幂等单 `biz_id` 等于请求里的 `source_id`。部分释放测试会断言幂等单 `reason` 等于请求原因。

---

## 7. 金额口径

| 币种 | 接口展示 | 落库最小单位 |
|---|---|---|
| GC | 整数字符串 | 1 GC = 1 |
| SC | 两位小数字符串 | 1 SC = 100 |

解析使用 `BigDecimal`，超出精度或无法精确换成 `long` 时拒绝。格式化使用 `BigDecimal`，不用浮点。

---

## 8. 与需求或旧清单的差异

| 点 | 当前代码 |
|---|---|
| hold 请求带 `idempotency_key` | 不接收。服务端用 `redeem_order_id:hold`。 |
| release 请求带 `user_id` | 当前必填，用于分片。 |
| release 用 `redeem_order_id+release` 做幂等键 | 当前要求调用方显式传 `idempotency_key`。 |
| 独立 hold 表 | 不存在。hold 记录就是 `wallet_idempotent` 中 `biz_type=REDEEM_HOLD` 或 `ADMIN_HOLD` 的成功行。 |
| Locked SC 列名 | 账户表列名是 `frozen`，接口字段是 `locked_sc_balance` / 摘要 `lockedScBalance`。后台详情与内部冻结接口在有权限时返回 `internalFreeze`，值为同一列合计。 |
| `source_id` 独立列 | 未建。credit / debit 复用 `biz_id`。 |
| `reason` 进流水 | 未建。只在幂等表。 |
| 无缝钱包 Bet / Payout / Cancel | 未实现。相关表已建但无业务代码。 |
| 10,000 QPS / 100 ms | 未在本领域做压测验收。 |
