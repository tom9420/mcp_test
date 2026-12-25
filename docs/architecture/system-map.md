# 系统地图

- 基线：`main` = `cc40a74e165be5c3485e130d9f6086d5aaea48fc`，加上本任务后台钱包配置、调账与异常队列。
- 模块、依赖、分片与不变量均按当前 Maven 模块、源码与 SQL 记录。
- 需求与实现差异见 [system-requirements.md](system-requirements.md)。

---

## 1. 领域地图索引

| 领域 | 文档 | 当前范围 |
|---|---|---|
| 用户与认证 | [domains/user-auth.md](domains/user-auth.md) | 用户库表、内部造数、Token 签发与校验、C 端登录态探测、登录注册配置读取、验证码发送与校验、手机号与邮箱注册、四种登录与第三方登录、绑定手机号与登录后弹窗、个人中心概要与安全状态、设置或找回邮箱密码、个人中心交易记录查询、用户侧银行卡查询、首次绑定与更换申请、账号限制表与 LOGIN 拦截。 |
| 管理后台登录与 RBAC | [domains/admin-rbac.md](domains/admin-rbac.md) | `config_db` 后台操作员、角色、权限、审计、登录注册配置、钱包配置、调账单、异常队列，以及密码登录、JWT、角色权限保存、配置发布、后台用户列表/详情/限制/内部冻结、后台钱包接口。 |
| 钱包与流水 | [domains/wallet-ledger.md](domains/wallet-ledger.md) | `wallet_xx` 账户、偏好、幂等、流水，以及开户、摘要、切币种、内部四条资金接口、C 端资金历史查询、后台内部冻结只读查询、人工调账与 `ADMIN_HOLD` / `ADMIN_RELEASE`。 |

配置库中的厂商、活动、风控、广告、分析表已出现在 SQL 中，但对应业务模块仍是骨架，本批不单开领域地图。这些表的存在不等于业务已实现。后台 RBAC 表也在 `config_db`，见后台领域地图。

---

## 2. 模块清单与职责

| 模块 | 当前职责 | 直接依赖 |
|---|---|---|
| `game-common` | 公共常量、错误码、统一 JSON 信封、UTC 时间、路径规范化。 | 无内部模块依赖。`pom.xml` 只有 Lombok 与测试依赖。 |
| `game-shard` | 用户库与钱包库数据源、Hikari 池、逻辑分片、物理路由、禁止 `USE`/`setCatalog` 的连接包装。 | `game-common`，以及 JDBC / MySQL 驱动。 |
| `game-user` | 用户创建、公开注册、四种登录、绑定手机号、个人中心资料只读查询、设置或找回邮箱密码、用户侧银行卡查询与绑定、账号限制读写与 LOGIN 拦截、后台用户列表检索、Argon2id 密码哈希、HMAC 访问 Token、验证码发送与校验。 | `game-common`、`game-shard`、MyBatis-Plus、BouncyCastle、Redis。 |
| `game-admin` | 后台操作员登录、HS256 JWT、七角色 RBAC、角色权限保存与审计写入、登录注册配置读取与发布、后台用户接口权限校验与限制审计、游戏目录名称查询、钱包配置与异常队列。不依赖 `game-wallet`。 | `game-common`、`game-user`、MyBatis-Plus。 |
| `game-wallet` | 开户、摘要、切币种、内部入账/扣减/冻结/释放、资金历史与交易记录只读查询、按用户分片只读冻结明细，以及人工加款/扣款/冻结/解冻。 | `game-common`、`game-shard`、MyBatis-Plus。 |
| `game-vendor` | 骨架。`package-info` 写明仅保留 Maven 模块。 | `game-common`、`game-shard`。 |
| `game-activity` | 骨架。 | `game-common`、`game-shard`。 |
| `game-risk` | 骨架。 | `game-common`、`game-shard`。 |
| `game-ad` | 骨架。 | `game-common`、`game-shard`。 |
| `game-analytics` | 骨架。 | `game-common`、`game-shard`。 |
| `game-ingest` | 骨架。 | `game-common`、`game-shard`。 |
| `game-gateway` | 骨架。 | `game-common`、`game-shard`。 |
| `game-boot-api` | 当前唯一承载已实现 HTTP 业务的启动模块。 | `game-common`、`game-user`、`game-admin`、`game-wallet`、`game-shard`、Spring Web。 |
| `game-boot-debit` | 启动骨架，注释写明本轮不新增业务接口。 | `game-shard`、Spring Web。 |
| `game-boot-ingest` | 启动骨架。 | `game-shard`、Spring Web。 |
| `game-boot-consumer` | 启动骨架。 | `game-shard`、Spring Web。 |

---

## 3. 允许的依赖方向

依赖只允许从启动模块指向业务模块，再指向基础设施与公共模块：

```text
game-boot-api
  -> game-user
  -> game-admin
  -> game-wallet
  -> game-shard
  -> game-common

game-boot-debit / game-boot-ingest / game-boot-consumer
  -> game-shard

game-vendor / game-activity / game-risk / game-ad / game-analytics / game-ingest / game-gateway
  -> game-common
  -> game-shard

game-user / game-wallet
  -> game-common
  -> game-shard

game-admin
  -> game-common
  -> game-user

game-shard
  -> game-common

game-common
  -> （无内部模块）
```

禁止反向依赖：`game-common` 不依赖任何业务或启动模块；`game-shard` 不依赖 `game-user` / `game-wallet`；业务模块不依赖 `game-boot-*`。

### 3.1 `game-common` 零 `spring-web`

- `game-common/pom.xml` 不引入 `spring-web` 或 `spring-boot-starter-web`。
- `scripts/check-java-redlines.sh` 扫描 `game-common` 的 `pom.xml`，出现 `spring-web` 即失败。
- HTTP 过滤器、Controller、参数解析只放在 `game-boot-api`。

### 3.2 `game-shard` 基础设施隔离边界

`game-shard` 只提供数据源与分片基础设施，不承载用户或钱包业务规则。

当前隔离手段：

- 用户库与钱包库使用独立数据源与独立事务管理器。
- 钱包连接经 `CatalogGuardDataSource` / `CatalogGuardConnection` 包装：拒绝 `USE`、`setCatalog`、`setSchema`。
- 业务 SQL 不写库名；由 `WalletMybatisConfiguration` 的动态表名拦截器把 `wallet_account`、`wallet_preference`、`wallet_ledger`、`wallet_idempotent` 改写为 `wallet_xx.table`。
- 当前线程的 `user_id` 放在 `WalletShardContext`，路由与表名改写共用该值。
- `QualifiedTable` 只允许 `wallet_00` … `wallet_63` 与合法表名拼出限定名。

`game-shard` 可以依赖 Spring JDBC，但不实现开户、记账、登录。

---

## 4. 分片规则

### 4.1 用户库与钱包库分离

| 库 | 内容 | 分片 |
|---|---|---|
| `user_db` | `user_account`、`user_credential`、`user_profile`、`user_device`、`user_oauth_binding`、`user_password_lock`、`user_refresh_token`、`user_bank_card`、`user_bank_card_replace`、`user_restriction` | 不分片。独立用户库。 |
| `config_db` | `shard_route`、`auth_config`、配置类表，后台 `admin_*` 表，以及 `wallet_config`、`wallet_adjust`、`wallet_exception`、`wallet_exception_action` | 不分片。与用户库同机初始化。 |
| `wallet_00` … `wallet_63` | 每个逻辑库一套钱包表 | 按 `user_id` 分片。 |

用户注册与登录只写用户库，不写资金库。公开注册在用户行提交后由启动模块调用已有零余额开户。登录不开钱包。钱包读写不访问用户库表。

### 4.2 `wallet_xx` 路由

- 逻辑分片数固定 **64**。
- 分片下标：`LogicalShard.indexOf(userId) = Long.hashCode(userId) & 63`。
- 逻辑库名：`wallet_%02d`，即 `wallet_00` … `wallet_63`。
- 首期物理映射（代码 `PhysicalShardMapping`，与 `V2_1__shard_route_seed.sql` 种子一致）：
  - `wallet_00`–`wallet_31` → `wallet-primary-0`
  - `wallet_32`–`wallet_63` → `wallet-primary-1`
- 运行时按 `user_id` 选物理主库，再在该实例上用 `wallet_xx.table` 访问对应逻辑库。
- 当前 Java **不读取** `config_db.shard_route`。迁库若只改表数据、不改代码映射，运行时路由不会跟着变。

同一物理实例上的多个逻辑库禁止靠连接级切库访问。

---

## 5. 冻结的全局不变量

下列口径已在当前代码或 DDL 中落地，后续改动不得 silently 偏离。若必须改，先改领域地图并走评审。

1. **UTC+0**：业务时间与 `serverTime` 使用 UTC+0。
2. **金额最小单位**：落库 `BIGINT`；接口金额 `BigDecimal`；禁止浮点。GC 为整数，SC 最多两位小数。
3. **禁止负余额**：`wallet_account` 有 `CHECK (available >= 0 AND frozen >= 0)`；扣减与冻结带余额条件更新。
4. **GC 与 SC 不兑换**：切币种只改 `wallet_preference.current_currency`。
5. **用户库与资金库隔离**：认证表在 `user_db`；资金表在 `wallet_xx`。
6. **按 `user_id` 单分片事务**：一次资金写只进入一个 `wallet_xx`。
7. **禁止连接级切库**：钱包连接拒绝 `USE` / `setCatalog` / `setSchema`。
8. **幂等唯一键**：`wallet_idempotent` 上 `(user_id, idem_key)` 与 `(biz_type, biz_id)`。
9. **流水业务唯一键**：`wallet_ledger` 上 `(biz_type, biz_id)`。
10. **幂等表不加 `FOR UPDATE`**：冲突后普通读重放。
11. **零金额不写流水**：金额为 0 时不改余额、不插 `wallet_ledger`，只保留幂等成功记录。
12. **资金接口不自动开户**：账户不存在返回 404。
13. **内部路径先规范化再鉴权**：`/internal/**` 与 `/api/internal/**` 需要 `X-Internal-Token`。
14. **C 端 `/api/**`（不含 `/api/internal/**` 与 `/api/admin/**`）必须带** `X-Client-Platform`、`X-App-Version`、`X-Device-Id`。
15. **密码只存 Argon2id 慢哈希**。
16. **`game-common` 不依赖 `spring-web`**。
17. **结构、索引或核心契约变更必须更新对应领域地图。**
18. **后台操作员与 C 端用户分离**：后台账号在 `config_db.admin_operator`，不写入 `user_account`。
19. **后台 `/admin/**` 与 `/api/admin/**` 使用密码 + JWT**：C 端 Token 与内部 Token 都不能通过后台鉴权。JWT 只证明身份，权限每次从库读取。

钱包连接池与钱包测试库固定 `READ-COMMITTED`，见 [system-requirements.md](system-requirements.md)。该项对用户库连接池尚未在 Java 侧同样显式固定。

---

## 6. 当前已实现的 HTTP 入口

全部由 `game-boot-api` 提供。

| 方法 | 路径 | 鉴权 |
|---|---|---|
| `GET` | `/api/system/time` | C 端 Header |
| `GET` | `/api/auth/session` | C 端 Header + Bearer Token |
| `GET` | `/api/auth/config` | C 端 Header |
| `POST` | `/api/auth/code/send` | C 端 Header；设密 / 绑手机场景另需用户 Token |
| `POST` | `/api/auth/code/verify` | C 端 Header |
| `POST` | `/api/auth/register/phone` | C 端 Header |
| `POST` | `/api/auth/register/email` | C 端 Header |
| `POST` | `/api/auth/login/phone` | C 端 Header |
| `POST` | `/api/auth/login/email/code` | C 端 Header |
| `POST` | `/api/auth/login/email/password` | C 端 Header |
| `POST` | `/api/auth/oauth/login` | C 端 Header |
| `POST` | `/api/auth/phone/bind` | C 端 Header + Bearer Token |
| `GET` | `/api/auth/post-login/check` | C 端 Header + Bearer Token |
| `GET` | `/api/user/profile/summary` | C 端 Header + Bearer Token |
| `GET` | `/api/user/security/status` | C 端 Header + Bearer Token |
| `GET` | `/api/user/transactions` | C 端 Header + Bearer Token |
| `POST` | `/api/auth/password/email/set` | C 端 Header；`source=profile` 另需用户 Token |
| `POST` | `/api/user/security/password/set` | C 端 Header + Bearer Token |
| `GET` | `/api/redeem/bank-card` | C 端 Header + Bearer Token |
| `POST` | `/api/redeem/bank-card/bind` | C 端 Header + Bearer Token |
| `POST` | `/api/redeem/bank-card/replace-request` | C 端 Header + Bearer Token |
| `GET` | `/api/wallet/summary` | C 端 Header + Bearer Token |
| `GET` | `/api/wallet/transactions` | C 端 Header + Bearer Token |
| `POST` | `/api/wallet/switch-currency` | C 端 Header + Bearer Token |
| `POST` | `/internal/users` | `X-Internal-Token` |
| `POST` | `/internal/auth/token` | `X-Internal-Token` |
| `POST` | `/internal/wallet/open` | `X-Internal-Token` |
| `POST` | `/api/internal/wallet/credit` | `X-Internal-Token` |
| `POST` | `/api/internal/wallet/debit` | `X-Internal-Token` |
| `POST` | `/api/internal/wallet/hold` | `X-Internal-Token` |
| `POST` | `/api/internal/wallet/release` | `X-Internal-Token` |
| `POST` | `/admin/auth/login` | 无。账号密码 |
| `GET` | `/admin/auth/me` | 后台 JWT |
| `POST` | `/admin/auth/logout` | 后台 JWT |
| `POST` | `/admin/permission/role/save` | 后台 JWT + 超管 + `permission.role.save` |
| `POST` | `/admin/auth/config/save` | 后台 JWT + `auth.config.save` |
| `GET` | `/admin/user/list` | 后台 JWT + `user.view` |
| `GET` | `/admin/user/detail` | 后台 JWT + `user.view`；内部冻结金额另需 `internal_freeze.view` |
| `GET` | `/admin/user/internal-freeze` | 后台 JWT + `internal_freeze.view` |
| `POST` | `/admin/user/status/update` | 后台 JWT + `user.restrict` |
| `GET` | `/api/admin/wallet/config` | 后台 JWT + `wallet.config.view` |
| `POST` | `/api/admin/wallet/config` | 后台 JWT + `wallet.config.save` |
| `POST` | `/api/admin/wallet/adjust` | 后台 JWT + `wallet.adjust` + `Idempotency-Key` |
| `GET` | `/api/admin/wallet/exception` | 后台 JWT + `wallet.exception.view` |
| `POST` | `/api/admin/wallet/exception` | 后台 JWT + `wallet.exception.process` |

无缝钱包回调、Redeem 建单与审核尚未实现。C 端资金历史与个人中心交易记录已实现。提现审核、银行卡更换审核、审计查询也不在本轮。登录注册配置读取与后台发布已实现。后台钱包配置、调账与异常队列已实现。验证码发送与校验已实现，热状态在 Redis。手机号与邮箱注册已实现。四种登录与第三方登录已实现。绑定手机号与登录后弹窗已实现。第一批登录后弹窗固定不弹 KYC。个人中心概要与安全状态已实现。设置或找回邮箱密码已实现。用户侧银行卡查询、首次绑定与更换申请已实现。后台用户列表、详情、账号限制与内部冻结查询已实现。
