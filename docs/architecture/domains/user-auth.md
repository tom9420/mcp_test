# 用户与认证领域地图

- 基线：`main` = `77db0fb9c63ea12bddaeccc7e0157c905fb25937`，加上本任务公开注册实现。
- 表结构以 `sql/mysql/V1__user.sql` 与 `sql/mysql/V8__user_register_identity.sql` 为准。
- 当前 Java 只读写其中一部分表。已建但尚未被业务代码使用的表单独标明。

---

## 1. 存储位置

用户与认证表全部在独立库 `user_db`，不按 `user_id` 拆到 `wallet_xx`。

初始化脚本：`scripts/init-logical-dbs.sh` 对 `user_db` 依次执行 `V1__user.sql` 与 `V8__user_register_identity.sql`。回滚：先 `sql/mysql/R8__user_register_identity.sql`，再 `sql/mysql/R1__user.sql`。Oracle 对照脚本为 `sql/oracle/V3__user_register_identity.sql` 与 `sql/oracle/R3__user_register_identity.sql`，只覆盖本次加列与唯一键；运行时仍是 MySQL 8.0。

---

## 2. 已实现的表、索引与唯一键

### 2.1 `user_account`

当前 Java 读写此表。

| 列 | 类型 | 约束 |
|---|---|---|
| `user_id` | `BIGINT NOT NULL` | 主键 |
| `login_name` | `VARCHAR(64) NOT NULL` | |
| `country_code` | `VARCHAR(8) NULL` | 手机号注册写入规范化国家码 |
| `phone` | `VARCHAR(20) NULL` | 手机号注册写入规范化号码 |
| `email` | `VARCHAR(128) NULL` | 邮箱注册写入小写邮箱 |
| `register_method` | `VARCHAR(16) NOT NULL DEFAULT 'INTERNAL'` | `PHONE` / `EMAIL` / `INTERNAL` |
| `agreement_version` | `VARCHAR(64) NULL` | 公开注册写入当时已发布协议版本 |
| `status` | `TINYINT NOT NULL DEFAULT 1` | 注释：1 正常 2 冻结 3 注销 |
| `register_ip` | `VARCHAR(64) NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(user_id)` |
| `UNIQUE KEY uk_login_name` | `(login_name)` |
| `UNIQUE KEY uk_country_phone` | `(country_code, phone)` |
| `UNIQUE KEY uk_email` | `(email)` |

内部造数写入 `user_id`、`login_name`、`register_method=INTERNAL`、`status=1`、`created_at`、`updated_at`。手机号、邮箱、国家码、协议版本保持 NULL。公开注册写入规范化身份、协议版本与 `register_ip`，并生成 `u` 加 `user_id` 的内部 `login_name`。空白身份值入库前转 NULL。`AccountStatus` 枚举目前只定义 `NORMAL(1)`。

### 2.2 `user_credential`

当前 Java 在提供了非空密码时写入此表。

| 列 | 类型 | 约束 |
|---|---|---|
| `user_id` | `BIGINT NOT NULL` | 主键 |
| `password_hash` | `VARCHAR(255) NOT NULL` | |
| `password_algo` | `VARCHAR(32) NOT NULL DEFAULT 'argon2id'` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(user_id)` |

无额外二级索引。明文密码不落库。

### 2.3 `user_profile`

当前 Java 在创建用户时插入空资料行。

| 列 | 类型 | 约束 |
|---|---|---|
| `user_id` | `BIGINT NOT NULL` | 主键 |
| `nickname` | `VARCHAR(64) NULL` | |
| `avatar_url` | `VARCHAR(255) NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(user_id)` |

当前插入只写 `user_id` 与 `updated_at`。没有资料查询或修改接口。

### 2.4 `user_device`

表已由 `V1__user.sql` 创建。当前没有对应 Entity、Mapper 或接口，业务代码不读写此表。

| 列 | 类型 | 约束 |
|---|---|---|
| `id` | `BIGINT NOT NULL AUTO_INCREMENT` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `device_id` | `VARCHAR(128) NOT NULL` | |
| `platform` | `VARCHAR(32) NOT NULL` | |
| `last_login_at` | `DATETIME(3) NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(id)` |
| `UNIQUE KEY uk_user_device` | `(user_id, device_id)` |
| `KEY idx_device_id` | `(device_id)` |

### 2.5 `user_refresh_token`

表已由 `V1__user.sql` 创建。当前没有对应 Entity、Mapper 或接口，业务代码不读写此表。现行访问 Token 是无状态 HMAC，不落此表。

| 列 | 类型 | 约束 |
|---|---|---|
| `id` | `BIGINT NOT NULL AUTO_INCREMENT` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `token_hash` | `CHAR(64) NOT NULL` | |
| `device_id` | `VARCHAR(128) NOT NULL` | |
| `expires_at` | `DATETIME(3) NOT NULL` | |
| `revoked_at` | `DATETIME(3) NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(id)` |
| `UNIQUE KEY uk_token_hash` | `(token_hash)` |
| `KEY idx_user_device` | `(user_id, device_id)` |
| `KEY idx_expires_at` | `(expires_at)` |

---

## 3. 已实现的 API

统一响应信封字段：`code`、`message`、`data`、`serverTime`。`serverTime` 为 UTC+0。

用户与认证接口的 JSON 字段目前是驼峰，例如 `loginName`、`userId`、`ttlSeconds`、`passwordSet`。这与钱包内部资金接口的蛇形字段不同。

### 3.1 内部造数与签发

这两条路径以 `/internal` 开头，需要 `X-Internal-Token`。它们不是公开注册或登录接口。内部造数继续使用调用方传入的 `loginName`。

#### `POST /internal/users`

请求：

| 字段 | 必填 | 说明 |
|---|---|---|
| `loginName` | 是 | 去空白后不可为空 |
| `password` | 否 | 非空时写入 Argon2id 哈希 |

成功 `data`：`userId`、`loginName`、`passwordSet`。

行为：

- 生成雪花 `user_id`。
- 同一事务写入 `user_account` 与 `user_profile`；有密码时再写 `user_credential`。
- `login_name` 冲突返回 409。
- 凭证插入失败时整笔回滚，不留下账户行。`MysqlUserWalletStoreTest` 覆盖该回滚。

#### `POST /internal/auth/token`

请求：

| 字段 | 必填 | 说明 |
|---|---|---|
| `userId` | 是 | 必须为正数 |
| `ttlSeconds` | 否 | 若提供，范围为 1 到 86400；缺省用 `game.auth.token-ttl-seconds`，配置默认 7200 |

成功 `data`：`userId`、`token`。

用户不存在返回 404。

### 3.2 C 端登录态探测

#### `GET /api/auth/session`

- 需要 C 端 Header：`X-Client-Platform`、`X-App-Version`、`X-Device-Id`。
- 需要 `Authorization: Bearer <token>`。
- 成功 `data`：`userId`。
- 缺 Token、Token 非法：401。
- Token 过期：401，`code = TOKEN_EXPIRED`。

该接口只验收 Token，不返回资料。

### 3.3 C 端登录注册配置读取

#### `GET /api/auth/config`

- 不要求用户登录。
- 需要 C 端 Header：`X-Client-Platform`、`X-App-Version`、`X-Device-Id`。
- 成功 `data`：`configVersion`、`authMethods`、`limits`、`agreementVersion`、`fixedRules`。
- `authMethods` 含手机/邮箱/第三方开关。`appleLogin` 仅当平台为 `ios` 且后台开关打开时为 true。
- `limits` 含短信与邮箱验证码频控。本接口只返回，不发送验证码。
- 热路径一次批量读取目录键，命中有界本地缓存；启动时初始化种子，读路径不再逐键补种。
- 缺 Header 或平台非法：400。

后台发布见 [admin-rbac.md](admin-rbac.md)。

### 3.4 验证码发送与校验

#### `POST /api/auth/code/send`

- 需要 C 端 Header：`X-Client-Platform`、`X-App-Version`、`X-Device-Id`。
- 请求：`scene`、`target`、`countryCode`。设备号只读 Header。
- 成功 `data`：`codeRequestId`、`cooldownSeconds`。不返回验证码。
- `scene`：`PHONE_REGISTER`、`PHONE_LOGIN`、`PHONE_BIND`、`EMAIL_REGISTER`、`EMAIL_LOGIN`、`EMAIL_PASSWORD_SET`、`EMAIL_PASSWORD_RESET`。
- `EMAIL_PASSWORD_SET` 与 `PHONE_BIND` 必须带用户 Bearer Token，未登录 401。其余场景不要求登录。
- 不查询账号是否存在。
- 对应注册 / 登录开关关闭时拒绝。
- 冷却期内拒绝重发。只有发送成功才计账号小时、账号日、IP 小时、设备小时。发送失败回滚预占计数。设备维度使用 `X-Device-Id`。
- IP 默认取直连地址。仅当直连地址属于 `game.auth.trusted-proxies`（精确 IP 或 CIDR）时才解析 `X-Forwarded-For`，并从右向左取第一个非可信代理的合法 IP。
- 短信与邮箱独立计数。同一邮箱各场景共享邮箱计数。
- 小时窗、日窗按 UTC+0。日计数持续到 UTC+0 次日 0 点。无论 `dailyFullNoAutoIncrease` 真假，都不在满 10 小时后清零或另给额度。
- 新码覆盖旧码。
- 频控、冷却、有效期读取当前已发布 `auth_config`。

#### `POST /api/auth/code/verify`

- 需要 C 端 Header。不要求用户登录。
- 请求：`scene`、`target`、`countryCode`、`code`、`codeRequestId`。
- 成功 `data`：`verifyToken`。校验成功后该验证码立即失效。
- 同一验证码版本错误次数达到固定值 5 后作废。
- `verifyToken` 绑定场景与规范化目标，带 TTL，签发时为未使用。公开注册会一次性消费该令牌。

验证码与频控存放 Redis，键前缀 `game:auth:code:`，全部带 TTL。验证码只存 HMAC 哈希。Redis 不可用时失败关闭。发送走可替换端口；未配置供应商时发送失败。

### 3.5 手机号注册与邮箱验证码注册

#### `POST /api/auth/register/phone`

- 需要 C 端 Header：`X-Client-Platform`、`X-App-Version`、`X-Device-Id`。不要求用户登录。
- 请求：`phone`、`countryCode`、`verifyToken`、`agreementAccepted`、`agreementVersion`。不收密码。
- 成功 `data`：`token`、`userId`。
- 请求出现非空 `password`：400，`REGISTER_PASSWORD_FORBIDDEN`。
- 未勾选协议：400，`REGISTER_AGREEMENT_REQUIRED`。
- 协议版本不是当前已发布版本，或格式非法：400，`REGISTER_AGREEMENT_MISMATCH`。
- `phoneRegister` 关闭：400，`CODE_METHOD_DISABLED`。
- `verifyToken` 必须是 `PHONE_REGISTER`，且目标等于规范化后的 `countryCode:phone`。无效、过期、已使用或场景/目标不匹配：400，`REGISTER_TOKEN_INVALID`。
- 同一 `countryCode + phone` 已存在：409，`PHONE_EXISTS`。
- 成功后签发既有 HMAC Token，不写 `user_credential`，并调用已有零余额开户。

#### `POST /api/auth/register/email`

- 需要 C 端 Header。不要求用户登录。
- 请求：`email`、`verifyToken`、`agreementAccepted`、`agreementVersion`。不收密码。
- 成功 `data`：`token`、`userId`、`passwordSet=false`。
- 请求出现非空 `password`：400，`REGISTER_PASSWORD_FORBIDDEN`。
- 协议、开关、令牌失败口径与手机号注册相同。`emailRegister` 关闭时拒绝。
- `verifyToken` 必须是 `EMAIL_REGISTER`，且目标等于 trim 并转小写后的邮箱。
- 同一邮箱已存在：409，`EMAIL_EXISTS`。
- 成功后不写 `user_credential`，并调用已有零余额开户。

注册主路径先校验 Header、参数、协议与开关，再一次性消费 `verifyToken`，然后在用户库同一事务写入 `user_account` 与 `user_profile`。唯一键冲突回滚用户事务。令牌在用户写入前消费；随后因重复账号失败时该令牌作废。用户提交成功后签发 Token，再开户。开户失败时注册接口返回失败，不回滚已提交的用户行。响应不返回手机号、邮箱、密码、验证码或 `verifyToken`。

### 3.6 尚未实现的认证能力

下列能力在需求材料中出现过，但当前仓库没有对应 Controller：

- 手机验证码登录、邮箱验证码登录、邮箱密码登录
- 第三方登录
- 绑定手机号
- 设置或找回邮箱密码
- 刷新 Token、吊销 Token、设备绑定

登录注册配置读取已实现，见 3.3。配置表在 `config_db.auth_config`，不在 `user_db`。验证码发送与校验已实现，见 3.4。手机号与邮箱注册已实现，见 3.5。

`PasswordHasher.matches` 已实现，但当前没有登录接口调用它。

---

## 4. 认证规则

### 4.1 C 端 Header

所有 `/api/**` 请求都要带：

| Header | 规则 |
|---|---|
| `X-Client-Platform` | 必填；只接受 `h5` / `android` / `ios`（比较前 trim 并转小写） |
| `X-App-Version` | 必填 |
| `X-Device-Id` | 必填 |

缺 Header 返回 400，`MISSING_CLIENT_HEADER`。平台非法返回 400，`INVALID_PLATFORM`。

`/api/internal/**` 不走 C 端 Header 过滤器，改走内部 Token。

### 4.2 内部 Token

- Header 名：`X-Internal-Token`。
- 配置项：`game.internal.token`，来自环境变量 `GAME_INTERNAL_TOKEN`。
- 保护规范化后的 `/internal/**` 与 `/api/internal/**`。
- 路径规范化：URL 解码、去掉 `;` 矩阵参数、折叠重复 `/`。
- Token 比较：`MessageDigest.isEqual`。
- 缺失或错误 Token：401，且不执行业务。
- 非测试启动时，内部 Token 或 `GAME_AUTH_TOKEN_SECRET` 为空则启动失败。

路径前缀匹配本身使用普通字符串比较，不是常量时间比较。

### 4.3 访问 Token

- 算法：HMAC-SHA256。
- 载荷：`userId.expiryEpochMilli`，再做 URL-safe Base64。
- 形态：`body.signature`。
- 签名比较：`MessageDigest.isEqual`。
- 过期判断：当前 UTC 毫秒 `>=` 过期毫秒即视为过期。
- 校验通过后还要确认 `user_account` 中该用户仍存在；不存在则 401。
- 当前不检查 `user_account.status` 是否为冻结或注销。
- 当前不把 Token 写入 `user_refresh_token`，也没有服务端吊销名单。

### 4.4 密码

- 算法：Argon2id。
- 参数：迭代 3、内存 16384 KB、并行度 1、盐 16 字节、哈希 32 字节。
- 存储格式：`argon2id$<iterations>$<memoryKb>$<salt>$<hash>`。
- `password_algo` 写入 `argon2id`。
- 内部创建时密码可空；空密码不写 `user_credential`。

### 4.5 用户 ID

- `user_id` 由 `SnowflakeIdGenerator` 生成。
- 工作节点来自必填配置 `game.user.id-worker-id`。

---

## 5. 与需求的差异

| 点 | 当前代码 |
|---|---|
| 完整注册登录 | 手机号与邮箱注册已实现。登录仍未实现。现有能力还包括内部造数、内部签发 Token、登录态探测、登录注册配置读取、验证码发送与校验。 |
| `user_device` / `user_refresh_token` | 表已建，代码未用。 |
| 登录后校验账户冻结/注销 | 未做。只确认用户行存在。 |
| 内部路径常量时间比较 | 路径已规范化；比较不是常量时间。Token 比较是常量时间。 |
