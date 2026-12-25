-- Oracle companion for wallet admin tables. Runtime in this repo remains MySQL.
CREATE TABLE wallet_config (
  config_key      VARCHAR2(64)   NOT NULL,
  config_value    VARCHAR2(255)  NOT NULL,
  value_type      VARCHAR2(16)   NOT NULL,
  readonly_flag   NUMBER(3)      DEFAULT 0 NOT NULL,
  config_version  NUMBER(10)     DEFAULT 1 NOT NULL,
  updated_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_wallet_config PRIMARY KEY (config_key)
);

CREATE TABLE wallet_adjust (
  adjust_id       NUMBER(19)     NOT NULL,
  user_id         NUMBER(19)     NOT NULL,
  currency        VARCHAR2(16)   NOT NULL,
  action          VARCHAR2(16)   NOT NULL,
  amount          NUMBER(19)     NOT NULL,
  reason          VARCHAR2(255)  NOT NULL,
  status          NUMBER(3)      NOT NULL,
  operator_id     NUMBER(19)     NOT NULL,
  hold_id         NUMBER(19)     NULL,
  ledger_id       NUMBER(19)     NULL,
  idem_key        VARCHAR2(128)  NOT NULL,
  funds_idem_key  VARCHAR2(128)  NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  updated_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_wallet_adjust PRIMARY KEY (adjust_id),
  CONSTRAINT uk_wallet_adjust_idem UNIQUE (idem_key),
  CONSTRAINT uk_wallet_adjust_funds UNIQUE (funds_idem_key),
  CONSTRAINT chk_wallet_adjust_amount CHECK (amount >= 0)
);
CREATE INDEX idx_wallet_adjust_user ON wallet_adjust (user_id, created_at);
CREATE INDEX idx_wallet_adjust_operator ON wallet_adjust (operator_id, created_at);
CREATE INDEX idx_wallet_adjust_hold ON wallet_adjust (hold_id);

CREATE TABLE wallet_exception (
  exception_id    NUMBER(19)     NOT NULL,
  user_id         NUMBER(19)     NOT NULL,
  currency        VARCHAR2(16)   NOT NULL,
  exception_type  VARCHAR2(32)   NOT NULL,
  status          NUMBER(3)      NOT NULL,
  detail          VARCHAR2(255)  NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  updated_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_wallet_exception PRIMARY KEY (exception_id)
);
CREATE INDEX idx_wallet_exception_status ON wallet_exception (status, created_at);
CREATE INDEX idx_wallet_exception_user ON wallet_exception (user_id, created_at);

CREATE TABLE wallet_exception_action (
  action_id       NUMBER(19)     NOT NULL,
  exception_id    NUMBER(19)     NOT NULL,
  action          VARCHAR2(32)   NOT NULL,
  reason          VARCHAR2(255)  NOT NULL,
  operator_id     NUMBER(19)     NOT NULL,
  process_status  VARCHAR2(32)   NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_wallet_exception_action PRIMARY KEY (action_id),
  CONSTRAINT uk_wallet_exception_action UNIQUE (exception_id, action)
);
CREATE INDEX idx_wallet_exception_act ON wallet_exception_action (exception_id, created_at);

INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('wallet.meta.configVersion', '1', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('minRedeemSc', '50.00', 'DECIMAL', 0, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('pendingRedeemMax', '1', 'INT', 0, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('gcIntegerOnly', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('scScale', '2', 'INT', 1, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('gcScConvertible', 'false', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('negativeBalanceForbidden', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);
INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at)
  VALUES ('kycRequiredForRedeem', 'true', 'BOOL', 1, 1, SYSTIMESTAMP);

INSERT INTO admin_permission (permission_id, permission_code, created_at)
  VALUES (7, 'wallet.config.view', SYSTIMESTAMP);
INSERT INTO admin_permission (permission_id, permission_code, created_at)
  VALUES (8, 'wallet.config.save', SYSTIMESTAMP);
INSERT INTO admin_permission (permission_id, permission_code, created_at)
  VALUES (9, 'wallet.adjust', SYSTIMESTAMP);
INSERT INTO admin_permission (permission_id, permission_code, created_at)
  VALUES (10, 'wallet.exception.view', SYSTIMESTAMP);
INSERT INTO admin_permission (permission_id, permission_code, created_at)
  VALUES (11, 'wallet.exception.process', SYSTIMESTAMP);

INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 7);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 8);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 9);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 10);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 11);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 7);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 8);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 9);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 10);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 11);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (7, 7);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (7, 10);
