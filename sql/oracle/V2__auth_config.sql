-- Oracle companion for login/register config. Runtime in this repo remains MySQL.
CREATE TABLE auth_config (
  config_key      VARCHAR2(64)   NOT NULL,
  config_value    VARCHAR2(255)  NOT NULL,
  value_type      VARCHAR2(16)   NOT NULL,
  readonly_flag   NUMBER(3)      DEFAULT 0 NOT NULL,
  config_version  NUMBER(10)     DEFAULT 1 NOT NULL,
  updated_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_auth_config PRIMARY KEY (config_key)
);

INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('auth.meta.configVersion', '1', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('phoneRegister', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('phoneLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailRegister', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailCodeLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailPasswordLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('googleLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('facebookLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('xLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('tiktokLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('appleLogin', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsAccountHourly', '5', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsAccountDaily', '20', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsIpHourly', '50', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsDeviceHourly', '20', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsCooldownSeconds', '60', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsTtlSeconds', '600', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('smsDailyFullNoAutoIncrease', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailAccountHourly', '5', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailAccountDaily', '20', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailIpHourly', '50', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailDeviceHourly', '20', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailCooldownSeconds', '60', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailTtlSeconds', '600', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailDailyFullNoAutoIncrease', 'true', 'BOOL', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('agreementVersion', '1.0.0', 'STRING', 0, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('phoneRegisterNoPassword', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('emailRegisterPasswordOptional', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('phoneLoginNoAutoRegister', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordMinLength', '8', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordMaxLength', '32', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordRequireLetterAndDigit', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordFailLockCount', '5', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordFailLockMinutes', '15', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordDailyUnlockCycles', '3', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('passwordLockDoesNotAffectCodeLogin', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('codeFailInvalidateCount', '5', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO auth_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('registerMustAcceptAgreement', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);

INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES
  (3, 'auth.config.save', SYSTIMESTAMP);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 3);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (2, 3);
