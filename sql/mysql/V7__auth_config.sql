-- login/register config lives in config_db. Do not change V6 admin RBAC semantics.
CREATE TABLE auth_config (
  config_key      VARCHAR(64)  NOT NULL,
  config_value    VARCHAR(255) NOT NULL,
  value_type      VARCHAR(16)  NOT NULL COMMENT 'BOOL/INT/STRING',
  readonly_flag   TINYINT      NOT NULL DEFAULT 0 COMMENT '1 fixed readonly',
  config_version  INT          NOT NULL DEFAULT 1,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录注册开关、频控与协议版本';

INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('auth.meta.configVersion', '1', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('phoneRegister', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('phoneLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('emailRegister', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('emailCodeLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('emailPasswordLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('googleLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('facebookLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('xLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('tiktokLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('appleLogin', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('smsAccountHourly', '5', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('smsAccountDaily', '20', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('smsIpHourly', '50', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('smsDeviceHourly', '20', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('smsCooldownSeconds', '60', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('smsTtlSeconds', '600', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('smsDailyFullNoAutoIncrease', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('emailAccountHourly', '5', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('emailAccountDaily', '20', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('emailIpHourly', '50', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('emailDeviceHourly', '20', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('emailCooldownSeconds', '60', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('emailTtlSeconds', '600', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('emailDailyFullNoAutoIncrease', 'true', 'BOOL', 0, 1, UTC_TIMESTAMP(3)),
  ('agreementVersion', '1.0.0', 'STRING', 0, 1, UTC_TIMESTAMP(3)),
  ('phoneRegisterNoPassword', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('emailRegisterPasswordOptional', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('phoneLoginNoAutoRegister', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordMinLength', '8', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordMaxLength', '32', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordRequireLetterAndDigit', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordFailLockCount', '5', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordFailLockMinutes', '15', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordDailyUnlockCycles', '3', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('passwordLockDoesNotAffectCodeLogin', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('codeFailInvalidateCount', '5', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('registerMustAcceptAgreement', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3));

INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES
  (3, 'auth.config.save', UTC_TIMESTAMP(3));

INSERT INTO admin_role_permission (role_id, permission_id) VALUES
  (1, 3),
  (2, 3);
