# 用户与认证领域地图

- 基线：`main` = `47c43b4156790643a69313e4b51847319288653c`，加上本任务后台用户查询、限制与内部冻结实现。
- 表结构以 `sql/mysql/V1__user.sql`、`sql/mysql/V8__user_register_identity.sql`、`sql/mysql/V9__user_login.sql`、`sql/mysql/V10__user_bank_card.sql` 与 `sql/mysql/V11__user_restriction.sql` 为准。
- 当前 Java 只读写其中一部分表。已建但尚未被业务代码使用的表单独标明。

---

## 1. 存储位置

用户与认证表全部在独立库 `user_db`，不按 `user_id` 拆到 `wallet_xx`。

初始化脚本：`scripts/init-logical-dbs.sh` 对 `user_db` 依次执行 `V1__user.sql`、`V8__user_register_identity.sql`、`V9__user_login.sql`、`V10__user_bank_card.sql` 与 `V11__user_restriction.sql`。回滚：先 `sql/mysql/R11__user_restriction.sql`，再 `R10__user_bank_card.sql`，再 `R9__user_login.sql`，再 `R8__user_register_identity.sql`，再 `R1__user.sql`。Oracle 对照脚本为 `sql/oracle/V3__user_register_identity.sql` / `R3`、`V4__user_login.sql` / `R4`、`V5__user_bank_card.sql` / `R5` 与 `V6__user_restriction.sql` / `R6`；运行时仍是 MySQL 8.0。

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
| `register_method` | `VARCHAR(16) NOT NULL DEFAULT 'INTERNAL'` | `PHONE` / `EMAIL` / `INTERNAL` / `OAUTH` |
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
| `KEY idx_status_created` | `(status, created_at, user_id)` |
| `KEY idx_register_method_created` | `(register_method, created_at, user_id)` |

内部造数写入 `user_id`、`login_name`、`register_method=INTERNAL`、`status=1`、`created_at`、`updated_at`。手机号、邮箱、国家码、协议版本保持 NULL。公开注册写入规范化身份、协议版本与 `register_ip`，并生成 `u` 加 `user_id` 的内部 `login_name`。空白身份值入库前转 NULL。`AccountStatus` 枚举目前只定义 `NORMAL(1)`。后台列表按 `user_id`、`email`、`country_code+phone`、`status`、`register_method` 精确查询，不做模糊匹配。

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

当前插入只写 `user_id` 与 `updated_at`。个人中心概要按主键读取 `nickname` 与 `avatar_url`。没有改昵称或选头像接口。

### 2.4 `user_device`

当前 Java 在登录成功后按 `uk_user_device` upsert。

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

### 2.5 `user_oauth_binding`

由 `V9__user_login.sql` 创建。第三方登录只按 `provider + provider_user_id` 匹配，不按第三方邮箱合并。

| 列 | 类型 | 约束 |
|---|---|---|
| `id` | `BIGINT NOT NULL AUTO_INCREMENT` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `provider` | `VARCHAR(16) NOT NULL` | `GOOGLE` / `FACEBOOK` / `X` / `TIKTOK` / `APPLE` |
| `provider_user_id` | `VARCHAR(128) NOT NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(id)` |
| `UNIQUE KEY uk_provider_uid` | `(provider, provider_user_id)` |
| `UNIQUE KEY uk_user_provider` | `(user_id, provider)` |
| `KEY idx_oauth_user_id` | `(user_id)` |

第三方首次创建账号时 `user_account.email` 保持 NULL，避免与已占用邮箱的 `uk_email` 冲突。

### 2.6 `user_password_lock`

由 `V9__user_login.sql` 创建。锁定状态以本表为准，不放 Redis。

| 列 | 类型 | 约束 |
|---|---|---|
| `user_id` | `BIGINT NOT NULL` | 主键 |
| `fail_count` | `INT NOT NULL DEFAULT 0` | |
| `locked_until` | `DATETIME(3) NULL` | |
| `utc_day` | `DATE NOT NULL` | UTC+0 自然日 |
| `unlock_cycle_count` | `INT NOT NULL DEFAULT 0` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

更新前按主键 `SELECT ... FOR UPDATE`。

### 2.7 `user_restriction`

由 `V11__user_restriction.sql` 创建。同一用户同一限制类型只有一行。有效限制 = `status=ACTIVE` 且 `expire_at > UTC+0 now`。LOGIN 限制不改 `user_account.status`。

| 列 | 类型 | 约束 |
|---|---|---|
| `restriction_id` | `BIGINT NOT NULL` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `restriction_type` | `VARCHAR(16) NOT NULL` | `LOGIN` / `PURCHASE` / `WITHDRAW` / `GAME` / `REWARD` |
| `status` | `TINYINT NOT NULL` | 1 有效 2 解除 |
| `reason` | `VARCHAR(255) NOT NULL` | |
| `remark` | `VARCHAR(255) NULL` | |
| `expire_at` | `DATETIME(3) NOT NULL` | |
| `operator_id` | `BIGINT NOT NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(restriction_id)` |
| `UNIQUE KEY uk_user_type` | `(user_id, restriction_type)` |
| `KEY idx_user_status_expire` | `(user_id, status, expire_at)` |

首次写入先锁 `user_account`，再 `INSERT IGNORE` 种子行，再按唯一键 `FOR UPDATE`。解除时显式把 `remark` 置 NULL。

### 2.8 `user_refresh_token`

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

### 2.9 `user_bank_card`

由 `V10__user_bank_card.sql` 创建。当前 Java 读写此表。单用户一张卡，唯一键是 `user_id`。同一银行账号不加全局唯一。

| 列 | 类型 | 约束 |
|---|---|---|
| `bank_card_id` | `BIGINT NOT NULL` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `holder_cipher` | `VARCHAR(512) NOT NULL` | 持卡人 AES-256-GCM 密文 |
| `holder_masked` | `VARCHAR(64) NOT NULL` | 持卡人脱敏值 |
| `bank_name` | `VARCHAR(64) NOT NULL` | |
| `routing_cipher` | `VARCHAR(512) NOT NULL` | Routing 密文 |
| `routing_last4` | `CHAR(4) NOT NULL` | |
| `account_cipher` | `VARCHAR(512) NOT NULL` | 账号密文 |
| `account_last4` | `CHAR(4) NOT NULL` | |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(bank_card_id)` |
| `UNIQUE KEY uk_user_bank_card_user` | `(user_id)` |

C 端查询只读展示列与末四位，不解密完整账号。

### 2.10 `user_bank_card_replace`

由 `V10__user_bank_card.sql` 创建。本任务只插入 `REVIEWING` 行，不实现后台审核结案。

| 列 | 类型 | 约束 |
|---|---|---|
| `replace_id` | `BIGINT NOT NULL` | 主键 |
| `user_id` | `BIGINT NOT NULL` | |
| `bank_card_id` | `BIGINT NOT NULL` | |
| `reason` | `VARCHAR(200) NOT NULL` | |
| `status` | `VARCHAR(16) NOT NULL` | 本任务写入 `REVIEWING` |
| `pending_user_id` | `BIGINT NULL` | 审核中等于 `user_id` |
| `created_at` | `DATETIME(3) NOT NULL` | |
| `updated_at` | `DATETIME(3) NOT NULL` | |

| 索引 | 列 |
|---|---|
| `PRIMARY KEY` | `(replace_id)` |
| `UNIQUE KEY uk_replace_pending_user` | `(pending_user_id)` |
| `KEY idx_replace_user_created` | `(user_id, created_at)` |
| `KEY idx_replace_card` | `(bank_card_id)` |

本表不保存账号、Routing 或持卡人。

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
- `EMAIL_PASSWORD_SET` 的规范化目标必须等于当前登录账号已绑定邮箱，否则 400，`PASSWORD_EMAIL_MISMATCH`。无邮箱账号返回 400，`PASSWORD_EMAIL_REQUIRED`。
- 除上述设密发码外，不查询账号是否存在。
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
- `verifyToken` 绑定场景与规范化目标，带 TTL，签发时为未使用。公开注册与验证码登录都会一次性消费该令牌。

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

### 3.6 四种登录与第三方登录

四条接口都需要 C 端 Header，不要求事先登录。开关与锁定参数读取当前已发布 `auth_config`。登录成功签发既有 HMAC Token，并 upsert `user_device`。登录不开钱包。

#### `POST /api/auth/login/phone`

- 请求：`phone`、`countryCode`、`verifyToken`。
- 消费 `PHONE_LOGIN` 且目标等于规范化 `countryCode:phone` 的令牌。
- `phoneLogin` 关闭：400，`CODE_METHOD_DISABLED`。
- 未注册：400，`LOGIN_ACCOUNT_NOT_FOUND`，不创建账号。
- 成功 `data`：`token`、`userInfo`。

#### `POST /api/auth/login/email/code`

- 请求：`email`、`verifyToken`。
- 消费 `EMAIL_LOGIN` 且目标等于 trim 后转小写的邮箱。
- 未注册拒绝且不自动开户。密码锁定不影响本接口。

#### `POST /api/auth/login/email/password`

- 请求：`email`、`password`。
- 未注册与密码错误同一口径：400，`LOGIN_PASSWORD_INVALID`。
- 未设密码：400，`LOGIN_PASSWORD_NOT_SET`。
- 连续错误达到已发布 `passwordFailLockCount` 后锁定 `passwordFailLockMinutes` 分钟。锁定期间不校验密码。
- 同一 UTC+0 自然日自动解锁周期达到 `passwordDailyUnlockCycles` 后，锁到次日 0 点。
- 密码正确清零失败计数与锁定。

#### `POST /api/auth/oauth/login`

- 请求：`provider`，以及 `authCode` 或 `token` 至少一项。平台只读 Header。走 `authCode` 时必须同时提交一次性 `state` 与 PKCE `codeVerifier`；服务端把二者哈希后写入 Redis 键 `game:auth:oauth:`，TTL 600 秒，重复提交拒绝。
- 只按 `provider + 平台用户 ID` 匹配；没有绑定则创建新账号。第三方邮箱即使已被占用也不合并。仅当 `email_verified=true` 时才采信第三方邮箱，且该邮箱不参与账号匹配。
- `APPLE` 仅 `ios` 且开关打开时可用。Apple `id_token` 必须按 JWKS 做 RS256 验签，并校验 `exp`/`nbf`/`iss`/`aud`；授权码换票使用环境变量中的私钥签发短期 ES256 `client_secret`。
- Google 直传令牌走 `tokeninfo` 并核对本应用 `aud`、`iss` 与 `exp`。Facebook 直传令牌先走 `debug_token` 核验 `is_valid` 与 `app_id`。X 与 TikTok 没有对等的应用归属自省，只接受服务端授权码换票。TikTok v2 换票表单使用 `client_key`，其余平台仍使用 `client_id`。登录匹配仍只按 `provider + 平台用户 ID`。
- 第三方响应、Apple identity token 的 header/payload 与 JWKS 使用 Jackson 解析。验签、算法白名单、`state`/PKCE 与 token 归属校验保持原规则。
- 成功 `data`：`token`、`bindPhoneStatus`、`userInfo`。
- 凭据只来自环境变量。未配置时该平台失败关闭。测试使用可控替身。

`verifyToken` 一旦消费成功，即使随后发现账号不存在，令牌也不恢复。

### 3.7 绑定手机号与登录后弹窗

两条接口都需要 C 端 Header 与用户 Bearer Token。第一批固定不弹 KYC，不实现 KYC 模块。

#### `POST /api/auth/phone/bind`

- 请求：`phone`、`countryCode`、`verifyToken`、`returnUrl`。
- 成功 `data`：`bindPhoneStatus=BOUND`、`returnUrl`。
- 消费 `PHONE_BIND` 且目标等于规范化 `countryCode:phone` 的令牌。`PHONE_REGISTER`、`PHONE_LOGIN` 令牌不能用于绑定。
- 当前账号已有手机号：409，`PHONE_ALREADY_BOUND`。本接口只做首次绑定。
- 规范化手机号已被其他账号占用：409，`PHONE_EXISTS`。占用由已有 `uk_country_phone` 裁决。
- 写入当前账号 `country_code`、`phone`。不改 `register_method`，不签发新 Token，不开钱包。
- 绑定成功后，该手机号可用于 `POST /api/auth/login/phone` 登录该账号。
- `returnUrl` 可选。服务端不请求该地址。非空时只接受以 `/` 开头且不以 `//` 开头的相对路径，最长 512。未传返回空串。
- 更新前按主键 `SELECT ... FOR UPDATE`，更新条件带 `phone IS NULL`。

#### `GET /api/auth/post-login/check`

- Query：`entrySource`，接受 `HOME`、`RECHARGE`、`WITHDRAW`、`REDEEM`。
- 成功 `data`：`kycPopup`、`kycUrl`、`bindPhonePrompt`、`bindRequiredLevel`。
- `kycPopup` 固定 `false`，`kycUrl` 固定空串。
- 已绑定手机：`bindPhonePrompt=false`，`bindRequiredLevel=NONE`。
- 邮箱或内部账号未绑：首页 `OPTIONAL`，资金入口 `REQUIRED`。
- 第三方未绑：首页与资金入口都是 `REQUIRED`。
- 纯只读，可在登录后独立调用。登录接口不新增弹窗字段。

### 3.8 个人中心概要与安全状态

两条接口都需要 C 端 Header 与用户 Bearer Token。用户只从 Token 取。只读，不开户，不写设备表。联系方式复用登录脱敏：手机保留末 4 位，邮箱保留本地部分首字符与域名。不返回完整手机号、完整邮箱、密码、密码哈希、登录名、注册 IP 或第三方平台用户 ID。

#### `GET /api/user/profile/summary`

- 成功 `data`：`userId`、`nickname`、`avatarUrl`、`registerMethod`、`boundMethod`、`emailMasked`、`phoneMasked`、`phoneStatus`、`kycStatus`、`passwordSet`、`vipLevel`、`gcBalance`、`scBalance`、`accountStatus`。
- `boundMethod` 为当前已绑定方式数组：有手机号则含 `PHONE`，有邮箱则含 `EMAIL`，再加上该用户 `user_oauth_binding` 中的提供方。内部造数且未绑定任何方式时为空数组。
- `phoneStatus`：有手机号为 `BOUND`，否则 `UNBOUND`。
- `kycStatus` 只读，KYC 未接入时为 `NONE`。`vipLevel` 只读，VIP 未接入时为 `0`。不实现 KYC/VIP 流程。
- `gcBalance` / `scBalance` 只返回可用余额。不返回 `lockedScBalance`、`internalFrozenSc` 或 `frozen`。
- 钱包行不存在或读取失败：500，`WALLET_SUMMARY_FAILED`，不返回零余额，也不返回半截资料。不自动开户。
- 凭证查询只读 `user_id` 与 `updated_at`，不选出 `password_hash`。有凭证行则 `passwordSet=true`。

#### `GET /api/user/security/status`

- 成功 `data`：`registerMethod`、`boundMethod`、`emailMasked`、`phoneMasked`、`passwordSet`、`lastPasswordUpdate`。
- 已设密码时 `lastPasswordUpdate` 为 `user_credential.updated_at` 的 UTC+0 ISO-8601；未设密码为 `null`。
- 不读钱包，不返回余额、KYC、VIP、昵称或头像。

缺 Token、非法 Token、过期 Token 返回 401。缺 C 端 Header 返回 400。

### 3.8.1 个人中心交易记录

#### `GET /api/user/transactions`

- 鉴权：C 端 Header + Bearer Token。用户只从 Token 取。KYC 不是查询前置。
- 第一批 `type`：`REDEEM`、`GAME`、`MANUAL_ADJUSTMENT`。`PURCHASE` 与 `ACTIVITY_REWARD` 返回空列表。
- `MANUAL_ADJUSTMENT` 在流水尚不能识别调账来源前返回空列表，内部 `CREDIT`/`DEBIT` 不会被标成人工调账。
- Game 按局聚合，返回局号、下注、中奖、可用余额前后。目录无大类列时 `gameCategory` 为 `null`。
- 不返回幂等键与内部冻结字段。

### 3.9 设置或找回邮箱密码

两条接口都需要 C 端 Header。密码规则读取已发布 `passwordMinLength`、`passwordMaxLength`、`passwordRequireLetterAndDigit`。确认密码必须一致。通过后写入 Argon2id 哈希，并调用 `LoginStore.clearPasswordLock`。不签发新 Token，不开钱包。

#### `POST /api/auth/password/email/set`

- 请求：`email`、`verifyToken`、`newPassword`、`confirmPassword`、`source`。`source` 只接受 `profile` 或 `reset`。
- 成功 `data`：`passwordSet=true`、`resetResult`。`reset` 时 `resetResult=true`，`profile` 时为 false。
- `source=profile` 必须登录。邮箱必须等于当前账号已绑定邮箱。登录、绑定邮箱与账号状态校验发生在消费 `EMAIL_PASSWORD_SET` 的 `verifyToken` 之前。
- `source=reset` 不要求登录。先校验并一次性消费 `EMAIL_PASSWORD_RESET` 的 `verifyToken`，再按 `uk_email` 查找账号并校验状态。找不到账号则失败且不创建账号。
- 密码规则失败发生在消费令牌之前。`reset` 路径上，令牌一旦消费成功，即使随后发现账号不存在或状态不允许，令牌也不恢复。写库失败同样不恢复已消费令牌。

#### `POST /api/user/security/password/set`

- 必须登录。请求：`emailCode`、`newPassword`、`confirmPassword`。
- 成功 `data`：`success=true`、`passwordSet=true`。
- 按当前账号已绑定邮箱读取邮箱通道当前验证码，要求 `scene=EMAIL_PASSWORD_SET`，校验成功后一次性消费。
- 密码规则、哈希写入与清锁与登录注册设密接口相同。

无邮箱账号不能设密。本任务不实现绑定邮箱。

### 3.10 用户侧银行卡查询、首次绑定与更换申请

三条接口都需要 C 端 Header 与用户 Bearer Token。用户只从 Token 取。JSON 字段用驼峰。`bankCardId` 与 `reviewId` 用十进制字符串。C 端与日志只出现脱敏值，不返回完整账号、完整 Routing、密文或密钥。绑卡数据在 `user_db`，不写 `wallet_xx`，不开户，不改余额。

状态机：`none` → 首次绑定成功 → `bound` → 更换申请成功 → `reviewing`。本任务没有从 `reviewing` 回到 `bound` 或 `none` 的出口。审核中旧卡仍绑定。

#### `GET /api/redeem/bank-card`

- 成功 `data`：`bankBindStatus`、`reviewStatus`、`bankCardId`、`maskedBank`、`reviewId`。
- 未绑卡：`bankBindStatus=none`，`reviewStatus=none`，其余为 `null`。
- 已绑卡：`bankBindStatus=bound`，返回当前卡脱敏信息。
- 审核中：`bankBindStatus=reviewing`，`reviewStatus=reviewing`，仍返回旧卡脱敏信息与当前 `reviewId`。
- `maskedBank`：`holderMasked`、`bankName`、`routingMasked`、`accountMasked`。账号为 `****` 加末四位，Routing 为 `*****` 加末四位，持卡人保留首字符。
- 纯只读。查询只读展示列与末四位，不解密完整账号。

#### `POST /api/redeem/bank-card/bind`

- 请求：`holder`、`bankName`、`routingNumber`、`accountNumber`。
- 持卡人 trim 后 2–64 字符，允许字母、空格、`.`、`'`、`-`。银行名 trim 后 2–64 字符。Routing 恰好 9 位数字且通过 ABA 校验和。账号 trim 后 4–17 位数字。
- 成功 `data`：`bankCardId`、`status=bound`。成功响应不回显账号、Routing、持卡人。
- 已有卡（含审核中）返回 409，`BANK_CARD_ALREADY_BOUND`，不覆盖旧卡。
- 先在事务外校验并加密，再单条插入。唯一键冲突直接 409，不回读快照。
- 账号、Routing、持卡人用 AES-256-GCM 加密落库。密钥来自环境变量 `GAME_BANK_CARD_AES_KEY`。同一银行账号不加全局唯一。

#### `POST /api/redeem/bank-card/replace-request`

- 请求：`bankCardId`、`reason`。原因 trim 后 1–200 字符。
- 成功 `data`：`reviewId`、`status=reviewing`。
- 未绑卡：409，`BANK_CARD_NOT_BOUND`。`bankCardId` 不是当前用户当前卡：404，`BANK_CARD_NOT_FOUND`。已在审核中：409，`BANK_CARD_REPLACE_PENDING`。
- 同一用户库事务内锁定当前卡行后插入 `REVIEWING` 申请。不改 `user_bank_card`，不接收新卡号。
- 后台审核、通过后解绑、拒绝回退不属于本任务。

缺 Token、非法 Token、过期 Token 返回 401。缺 C 端 Header 返回 400。校验失败返回 400，`BAD_REQUEST`，消息不含字段值。

### 3.11 尚未实现的认证能力

下列能力在需求材料中出现过，但当前仓库没有对应 Controller：

- 刷新 Token、吊销 Token

登录注册配置读取已实现，见 3.3。验证码发送与校验已实现，见 3.4。手机号与邮箱注册已实现，见 3.5。四种登录已实现，见 3.6。绑定手机号与登录后弹窗已实现，见 3.7。个人中心概要与安全状态已实现，见 3.8。个人中心交易记录已实现，见 3.8.1。设置或找回邮箱密码已实现，见 3.9。用户侧银行卡查询、首次绑定与更换申请已实现，见 3.10。

---

## 4. 认证规则

### 4.1 C 端 Header

所有 `/api/**` 请求都要带：

| Header | 规则 |
|---|---|
| `X-Client-Platform` | 必填；只接受 `h5` / `android` / `ios`（比较前 trim 并转小写）；长度不超过 32，与 `user_device.platform` 列宽一致 |
| `X-App-Version` | 必填 |
| `X-Device-Id` | 必填；长度不超过 128，与 `user_device.device_id` 列宽一致 |

缺 Header 返回 400，`MISSING_CLIENT_HEADER`。`X-Device-Id` 或 `X-Client-Platform` 超长时，在任何登录副作用之前返回 400，`BAD_REQUEST`。平台非法返回 400，`INVALID_PLATFORM`。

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
- 存在有效 `LOGIN` 限制时，登录、内部签发 Token 与后续 C 端 Token 校验都拒绝，返回 `LOGIN_ACCOUNT_DISABLED`。
- 当前不把 Token 写入 `user_refresh_token`，也没有服务端吊销名单。

### 4.4 密码

- 算法：Argon2id。
- 参数：迭代 3、内存 16384 KB、并行度 1、盐 16 字节、哈希 32 字节。
- 存储格式：`argon2id$<iterations>$<memoryKb>$<salt>$<hash>`。
- `password_algo` 写入 `argon2id`。
- 内部创建时密码可空；空密码不写 `user_credential`。
- C 端设密与找回读取已发布长度和字母数字规则，确认密码一致后写入或覆盖 `user_credential`。

### 4.5 用户 ID

- `user_id` 由 `SnowflakeIdGenerator` 生成。
- 工作节点来自必填配置 `game.user.id-worker-id`。

---

## 5. 与需求的差异

| 点 | 当前代码 |
|---|---|
| 完整注册登录 | 手机号与邮箱注册、四种登录、绑定手机号与登录后弹窗、个人中心概要与安全状态、个人中心交易记录、设置或找回邮箱密码、用户侧银行卡查询/首次绑定/更换申请已实现。现有能力还包括内部造数、内部签发 Token、登录态探测、登录注册配置读取、验证码发送与校验。第一批登录后弹窗固定不弹 KYC。后台银行卡审核未实现。 |
| `user_refresh_token` | 表已建，代码未用。登录成功会写 `user_device`。 |
| 登录后校验账户冻结/注销 | 登录读取 `user_account.status`，非正常状态返回 `LOGIN_ACCOUNT_DISABLED`。`AccountStatus` 目前只定义 `NORMAL(1)`。有效 `LOGIN` 限制同样返回该码，但不改 `user_account.status`。 |
| 内部路径常量时间比较 | 路径已规范化；比较不是常量时间。Token 比较是常量时间。 |
