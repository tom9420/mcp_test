# 管理后台登录与 RBAC 领域地图

- 基线：`main` = `6ef8149cf147ff8219a180c4248dc2990f3d17a2`，加上本任务后台钱包配置、调账与异常队列。
- 表结构以 `sql/mysql/V6__admin.sql` 为准。回滚：`sql/mysql/R6__admin.sql`。Oracle 对照脚本：`sql/oracle/V1__admin.sql`、`sql/oracle/R1__admin.sql`。
- 钱包配置、调账单、异常队列以 `sql/mysql/V13__wallet_admin.sql` 为准。回滚：`sql/mysql/R13__wallet_admin.sql`。Oracle 对照：`sql/oracle/V8__wallet_admin.sql`、`sql/oracle/R8__wallet_admin.sql`。
- 运行时仍使用 MySQL。Oracle 脚本只提供双库回滚方案。

---

## 1. 存储位置

后台表全部在 `config_db`，与 C 端 `user_db` 分离。后台操作员不写入 `user_account`。

初始化：`scripts/init-logical-dbs.sh` 对 `config_db` 依次执行 `V6__admin.sql`、`V7__auth_config.sql`、`V13__wallet_admin.sql`。

---

## 2. 表、索引与唯一键

### 2.1 `admin_role`

| 列 | 类型 | 约束 |
|---|---|---|
| `role_id` | `BIGINT NOT NULL` | 主键 |
| `role_code` | `VARCHAR(32) NOT NULL` | |
| `role_name` | `VARCHAR(64) NOT NULL` | |
| `status` | `TINYINT NOT NULL DEFAULT 1` | 1 正常 2 停用 |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(role_id)` |
| `UNIQUE KEY uk_role_code` | `(role_code)` |

种子角色：`SUPER_ADMIN`、`OPERATIONS`、`CUSTOMER_SERVICE`、`FINANCE`、`RISK`、`CHANNEL_OPERATIONS`、`READONLY_AUDIT`。

### 2.2 `admin_permission`

| 列 | 类型 | 约束 |
|---|---|---|
| `permission_id` | `BIGINT NOT NULL` | 主键 |
| `permission_code` | `VARCHAR(64) NOT NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(permission_id)` |
| `UNIQUE KEY uk_permission_code` | `(permission_code)` |

权限码：`admin.session`、`permission.role.save`、`auth.config.save`、`wallet.config.view`、`wallet.config.save`、`wallet.adjust`、`wallet.exception.view`、`wallet.exception.process`。`auth.config.save` 由 `sql/mysql/V7__auth_config.sql` 追加，默认授予 `SUPER_ADMIN` 与 `OPERATIONS`。钱包权限由 `V13__wallet_admin.sql` 追加：`SUPER_ADMIN` 与 `FINANCE` 授予全部五项，`READONLY_AUDIT` 只授予两个 view。

### 2.3 `admin_role_permission`

| 列 | 类型 | 约束 |
|---|---|---|
| `role_id` | `BIGINT NOT NULL` | 联合主键 |
| `permission_id` | `BIGINT NOT NULL` | 联合主键 |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(role_id, permission_id)` |
| `KEY idx_permission_id` | `(permission_id)` |

### 2.4 `admin_operator`

| 列 | 类型 | 约束 |
|---|---|---|
| `operator_id` | `BIGINT NOT NULL` | 主键 |
| `login_name` | `VARCHAR(64) NOT NULL` | |
| `password_hash` | `VARCHAR(255) NOT NULL` | |
| `password_algo` | `VARCHAR(32) NOT NULL DEFAULT 'argon2id'` | |
| `status` | `TINYINT NOT NULL DEFAULT 1` | 1 正常 2 停用 |
| `failed_count` | `INT NOT NULL DEFAULT 0` | |
| `locked_until` | `DATETIME(3) NULL` | |
| `token_version` | `INT NOT NULL DEFAULT 1` | |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(operator_id)` |
| `UNIQUE KEY uk_login_name` | `(login_name)` |

明文密码不落库。部署时若尚无超管，用环境变量种子创建一个超管。没有后台自助注册。

### 2.5 `admin_operator_role`

| 列 | 类型 | 约束 |
|---|---|---|
| `operator_id` | `BIGINT NOT NULL` | 主键 |
| `role_id` | `BIGINT NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(operator_id)` |
| `KEY idx_role_id` | `(role_id)` |

一名操作员当前只绑定一个角色。

### 2.6 `admin_audit_log`

| 列 | 类型 | 约束 |
|---|---|---|
| `audit_id` | `BIGINT NOT NULL` | 主键 |
| `operator_id` | `BIGINT NOT NULL` | |
| `action` | `VARCHAR(64) NOT NULL` | |
| `reason` | `VARCHAR(255) NOT NULL` | |
| `before_value` | `TEXT NOT NULL` | |
| `after_value` | `TEXT NOT NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(audit_id)` |
| `KEY idx_operator_created` | `(operator_id, created_at)` |

角色权限保存、登录注册配置发布、钱包配置发布、人工调账与异常处理都会写入审计。不提供审计查询接口。

### 2.7 `auth_config`

表结构以 `sql/mysql/V7__auth_config.sql` 为准。回滚：`sql/mysql/R7__auth_config.sql`。Oracle 对照：`sql/oracle/V2__auth_config.sql`、`sql/oracle/R2__auth_config.sql`。

| 列 | 类型 | 约束 |
|---|---|---|
| `config_key` | `VARCHAR(64) NOT NULL` | 主键 |
| `config_value` | `VARCHAR(255) NOT NULL` | |
| `value_type` | `VARCHAR(16) NOT NULL` | `BOOL` / `INT` / `STRING` |
| `readonly_flag` | `TINYINT NOT NULL DEFAULT 0` | 1 固定只读 |
| `config_version` | `INT NOT NULL DEFAULT 1` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(config_key)` |

一行一个配置键。可写项：方式开关、验证码频控、协议版本。固定规则只读。

### 2.8 `wallet_config`

| 列 | 类型 | 约束 |
|---|---|---|
| `config_key` | `VARCHAR(64) NOT NULL` | 主键 |
| `config_value` | `VARCHAR(255) NOT NULL` | |
| `value_type` | `VARCHAR(16) NOT NULL` | `BOOL` / `INT` / `DECIMAL` / `STRING` |
| `readonly_flag` | `TINYINT NOT NULL DEFAULT 0` | 1 固定只读 |
| `config_version` | `INT NOT NULL DEFAULT 1` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

可写项：`minRedeemSc`、`pendingRedeemMax`。固定只读：`gcIntegerOnly`、`scScale`、`gcScConvertible`、`negativeBalanceForbidden`、`kycRequiredForRedeem`。

### 2.9 `wallet_adjust`

人工调账单，只追加不删除。`UNIQUE KEY uk_adjust_idem (idem_key)` 保证同一 `Idempotency-Key` 只对应一笔 `adjust_id`。资金幂等键为 `ADJUST:{adjust_id}`。

### 2.10 `wallet_exception` 与 `wallet_exception_action`

异常队列建表后为空。处理只追加 `wallet_exception_action` 并更新状态，不删除异常行。不提供后台人工登记入口。

---

## 3. API

统一响应信封字段：`code`、`message`、`data`、`serverTime`。后台 JSON 字段为驼峰。

`/admin/**` 与 `/api/admin/**` 不走 C 端 Header，也不走内部 Token。除登录外都要求后台 JWT。

### 3.1 `POST /admin/auth/login`

请求：`loginName`、`password`。

成功 `data`：`operatorId`、`token`、`roleCode`。

- 密码 8–32 位，须含字母和数字。
- 连续失败 5 次锁定 15 分钟。
- 停用账号或停用角色不能登录。

### 3.2 `GET /admin/auth/me`

需要 `Authorization: Bearer <admin jwt>`。

成功 `data`：`operatorId`、`loginName`、`roleCode`、`permissions`。

JWT 只证明身份。每次请求读取库中最新账号状态、角色状态和权限。

### 3.3 `POST /admin/auth/logout`

需要后台 JWT。成功后递增 `token_version`，旧 JWT 下一次请求失效。

### 3.4 `POST /admin/permission/role/save`

请求：`roleCode`、`permissions`、`reason`。

成功 `data`：`roleId`。

- 未登录 401。
- 非超管或缺 `permission.role.save`：403。
- 无 `reason`：拒绝，权限不变。
- 只更新已有角色的权限，不新建角色。
- 操作员不能修改自己当前角色的权限。
- 成功后写下审计：操作者、原因、前后值。

### 3.5 `POST /admin/auth/config/save`

请求：`configKey`、`value`、`reason`。

成功 `data`：`result`、`configKey`、`value`、`configVersion`。

- 未登录 401。
- 缺 `auth.config.save`：403。
- 无 `reason`：拒绝，配置不变。
- `reason` 长度超过 255：400，配置与审计不变。
- `agreementVersion` 只接受数字点分版本，拒绝 HTML 或脚本字符。
- 固定规则键：拒绝，配置不变。
- 同一事务内锁定版本行，校验至少保留一种注册方式，更新配置并递增版本，写入准确前后值审计。
- 发布成功后失效配置缓存。
- 不提供后台配置查询接口，也不提供审计查询接口。

### 3.6 `GET /api/admin/wallet/config`

需要后台 JWT 与 `wallet.config.view`。返回当前值、类型、是否只读、配置版本。

### 3.7 `POST /api/admin/wallet/config`

需要后台 JWT 与 `wallet.config.save`。请求：`configKey`、`value`、`reason`。固定项拒绝。无原因拒绝。成功递增版本并写审计前后值。

### 3.8 `POST /api/admin/wallet/adjust`

需要后台 JWT 与 `wallet.adjust`，以及 Header `Idempotency-Key`。请求：`userId`、`currency`、`action`、`amount`、`reason`；解冻另需 `holdId`。有权限提交即改余额，不做双人复核。改余额走 `WalletFundsService`，禁止直接更新 `wallet_account`。

### 3.9 `GET /api/admin/wallet/exception`

需要后台 JWT 与 `wallet.exception.view`。分页查询空队列或已有异常行。

### 3.10 `POST /api/admin/wallet/exception`

需要后台 JWT 与 `wallet.exception.process`。只记录处理，不改余额。无原因拒绝。不提供登记接口。

---

## 4. 认证规则

- 登录方式：密码 + JWT（HS256）。
- C 端 HMAC Token 不能通过后台鉴权。
- 内部 `X-Internal-Token` 不能通过后台鉴权。
- 路径先规范化，再匹配 `/admin` 与 `/api/admin` 前缀。
- 账号停用或角色停用后，已签发 JWT 的下一次请求拒绝。
- 数据范围不在本轮。
