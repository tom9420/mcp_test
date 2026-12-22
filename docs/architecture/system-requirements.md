# 系统需求与当前实现对照

- 基线：`tom9420/mcp_test` 的 `main` = `8b25800931c96106feaee050070fe9d11d68e9ef`（已合并 B1-T01、B1-T02、B1-T10、B1-T11 / PR #5）。
- 本文只记录需求，以及当前代码与 SQL 实际做到的程度。未实现的目标写成需求，并标明今日代码行为。
- 表、列、索引、接口路径均以仓库内迁移与源码为准。

---

## 1. 性能

### 1.1 需求

- 目标吞吐：**10,000 QPS**。
- 目标时延：**响应低于 100 ms**。
- 热路径 SQL 必须走索引。
- 热路径禁止 `type=ALL` 全表扫描。
- 热路径禁止跨分片查询。

### 1.2 当前代码实际做到的

- 仓库内没有 10,000 QPS 压测，也没有 100 ms 时延验收。上述数字是需求目标，不是已测得的容量。
- 资金热路径按单个 `user_id` 路由到一个逻辑库 `wallet_xx`，SQL 经动态表名改写为 `wallet_xx.table`。单次资金事务不跨用户、不跨逻辑库。
- 当前资金与摘要热路径使用的定位条件：
  - `wallet_account`：`PRIMARY KEY (user_id, currency)`。`lockAccount` / `findAccount` / 条件更新均带 `user_id` 与 `currency`。
  - `wallet_idempotent`：按 `(user_id, idem_key)` 读 `uk_user_idem`；按 `id` 读主键。
  - `wallet_ledger`：插入；按 `ledger_id` 读主键。
  - `wallet_preference`：`PRIMARY KEY (user_id)`。
- 释放路径的已释放金额汇总 SQL 为：

```sql
SELECT COALESCE(SUM(amount), 0)
FROM wallet_idempotent
WHERE user_id = ? AND direction = ? AND status = ? AND result_code = ?
```

  该表已有索引：`PRIMARY KEY (id)`、`UNIQUE KEY uk_user_idem (user_id, idem_key)`、`UNIQUE KEY uk_biz (biz_type, biz_id)`、`KEY idx_user_created (user_id, created_at)`。汇总条件没有单独的 `(user_id, direction, status, result_code)` 索引。本文未跑 `EXPLAIN`，因此不把“热路径已无 `type=ALL`”写成已验收事实。
- `config_db.shard_route` 已建表并写入首期 64 行映射，但当前 Java 路由不读该表，使用代码内 `PhysicalShardMapping`。

---

## 2. 数据库与一致性

### 2.1 需求

- 数据库：MySQL 8.0。
- 钱包连接池与测试库显式固定为 `READ-COMMITTED`。
- 幂等唯一键冲突后的回读保持无锁普通读；不对幂等表 `FOR UPDATE`。
- 资金使用最小单位，类型为 `long` 或 `BigDecimal`，禁止浮点。

### 2.2 当前代码实际做到的

| 项 | 当前实现 |
|---|---|
| MySQL 版本 | 本地 Compose 使用 `mysql:8.0.46`；Testcontainers 使用 `mysql:8.0`。 |
| 钱包连接池隔离级别 | `HikariDataSources` 对钱包池设置 `TRANSACTION_READ_COMMITTED`。用户库池未设置该属性。 |
| 本地钱包实例 | `docker/mysql/wallet.cnf` 含 `transaction-isolation=READ-COMMITTED`。用户库 `docker/mysql/user.cnf` 同样写了该隔离级别。 |
| 测试库 | `MysqlWalletFundsTest` 与 `MysqlUserWalletStoreTest` 的钱包容器启动参数为 `--transaction-isolation=READ-COMMITTED`，JDBC URL 追加 `sessionVariables=transaction_isolation='READ-COMMITTED'`。用户库测试容器未显式固定隔离级别。`MysqlWalletFundsTest.walletIsolationIsReadCommitted` 断言两台钱包测试库为 `READ-COMMITTED`。 |
| 幂等回读 | `findIdempotentByUserAndKey` 为普通 `SELECT ... WHERE user_id = ? AND idem_key = ?`，无 `FOR UPDATE`。唯一键冲突后走同一普通读重放。 |
| 账户行锁 | `lockAccount` 对 `wallet_account` 使用 `FOR UPDATE`，锁的是账户行，不是幂等表。 |
| 金额类型 | 接口入参 `amount` 为 `BigDecimal`；落库与内部计算为 `long` 最小单位。GC 最小单位为 1，SC 最小单位为 0.01。源码中未使用 `float` / `double`。 |

资金写路径在单用户分片事务内完成：先普通读幂等单，再锁账户行，再插入幂等单，再条件更新余额，非零金额写流水，最后把幂等单标为成功。

---

## 3. 时区与审计

### 3.1 需求

- 全站 UTC+0。
- 关键资金操作保留 `source_id` 与 `reason`，便于追溯。

### 3.2 当前代码实际做到的

- `UtcTimes` 使用 `Clock.systemUTC()`，对外时间为带 `Z` 的 ISO-8601。
- `ApiResponse.serverTime` 始终为 UTC+0。
- `GET /api/system/time` 返回 `timezone = UTC+0`。
- `game-boot-api` 的 `spring.jackson.time-zone` 为 `UTC`。
- 用户与钱包落库时间由 `LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC)` 写入 `DATETIME(3)`。
- **`source_id`（PR #5 之后的实现）**：
  - 仅入账、扣减请求体有字段 `source_id`，必填，最长 64。
  - 代码把它写入 `wallet_idempotent.biz_id` 与 `wallet_ledger.biz_id`。
  - 表上没有名为 `source_id` 的列。
  - hold 使用 `redeem_order_id` 作为 `biz_id`，没有 `source_id`。
  - release 的幂等单与流水 `biz_id` 写入该幂等行自己的 `id` 字符串，不接收 `source_id`。
- **`reason`（PR #5 之后的实现）**：
  - 列在 `wallet_idempotent.reason VARCHAR(64) NULL`。全新库由当前 `V3__wallet_logical.sql` 建出该列；已有库可用 `V5__wallet_idempotent_reason.sql` 追加。回滚脚本为 `R5__wallet_idempotent_reason.sql`。
  - 仅 release 写入 `reason`，必填，最长 64。
  - `wallet_ledger` 没有 `reason` 列。
  - `scripts/init-logical-dbs.sh` 与 Testcontainers 初始化目前执行 V3、V4，不执行 V5。因为当前 V3 已包含 `reason`，按这两处脚本新建的库仍有该列。

---

## 4. 安全与测试底线

### 4.1 需求

- 内部路径先规范化，再做常量时间比较。
- 资金变动、幂等、并发、分片任务必须有真实 MySQL Testcontainers 行为测试。
- 表结构、索引或核心契约变更时，必须同步更新对应领域地图。

### 4.2 当前代码实际做到的

**内部路径规范化：已实现。**

`RequestPaths.normalize` 依次做 URL 解码、去掉 `;` 矩阵参数、折叠重复 `/`。`InternalAuthFilter` 用规范化后的路径匹配 `/internal` 与 `/api/internal` 前缀。`InternalAuthApiTest` 覆盖编码路径、矩阵参数、双斜杠绕过。

**常量时间比较：部分实现。**

- 内部 Token 使用 `MessageDigest.isEqual` 比较字节。
- 访问 Token 的 HMAC 签名同样使用 `MessageDigest.isEqual`。
- 路径前缀匹配使用 `String.equals` 与 `startsWith`，不是常量时间比较。需求中的“路径常量时间比较”尚未按该口径落地。

**Testcontainers：已有真实 MySQL 行为测试，覆盖面如下。**

| 测试类 | 覆盖 |
|---|---|
| `MysqlUserWalletStoreTest` | 用户库读写、登录名冲突、凭证失败回滚、按 `user_id` 路由到对应物理库与 `wallet_xx`、动态表名写出限定表名、开户失败回滚。 |
| `MysqlWalletFundsTest` | 入账写流水、零元不写流水、部分释放、幂等重试、幂等冲突、未开户 404 且不插账户、钱包库 `READ-COMMITTED`、并发扣减与释放只写一次流水、非正常账户拒绝、流水唯一键冲突回滚、同一 `source_id` 换幂等键拒绝。 |

`WalletFundsApiTest`、`UserAuthApiTest`、`WalletApiTest` 默认走内存存储，不能替代上述 MySQL 行为测试。

**领域地图同步：本批文档新建后生效。**

仓库此前没有 `docs/architecture/domains/`。从本批文档起，用户与认证见 [domains/user-auth.md](domains/user-auth.md)，钱包与流水见 [domains/wallet-ledger.md](domains/wallet-ledger.md)。之后若改表、索引或核心契约，必须改对应领域地图。

---

## 5. 需求与今日代码差异摘要

| 需求 | 今日代码 |
|---|---|
| 10,000 QPS、响应低于 100 ms | 未压测、未做时延验收。 |
| 热路径禁止 `type=ALL` | 多数热路径按主键或唯一键定位；释放汇总 SQL 无专用复合索引，且未提交 `EXPLAIN` 证据。 |
| 钱包连接池与测试库固定 `READ-COMMITTED` | 钱包池、钱包 Compose 配置、钱包测试库已固定。用户库连接池与用户库测试容器未在 Java/Testcontainers 侧显式固定。 |
| 幂等冲突无锁普通读，不对幂等表 `FOR UPDATE` | 已按此实现。账户行仍 `FOR UPDATE`。 |
| 资金用最小单位 `long` / `BigDecimal` | 已按此实现。 |
| 全站 UTC+0 | 已按此实现。 |
| 关键资金操作保留 `source_id` 与 `reason` | `source_id` 只存在于入账/扣减请求，落库列名为 `biz_id`。`reason` 只存在于 `wallet_idempotent`，且仅 release 写入。 |
| 内部路径规范化且常量时间比较 | 路径已规范化；Token 比较为常量时间；路径前缀比较不是常量时间。 |
| 资金/幂等/并发/分片必须有 MySQL Testcontainers 测试 | 已有 `MysqlUserWalletStoreTest` 与 `MysqlWalletFundsTest`。 |
| 结构或契约变更必须更新领域地图 | 本批文档建立该约定；此前仓库无领域地图。 |
