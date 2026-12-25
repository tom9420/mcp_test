-- wallet admin config, adjust tickets, and exception queue live in config_db.
-- Do not change V6/V7 admin or auth_config semantics. V10-V12 reserved for parallel tasks.

CREATE TABLE wallet_config (
  config_key      VARCHAR(64)  NOT NULL,
  config_value    VARCHAR(255) NOT NULL,
  value_type      VARCHAR(16)  NOT NULL COMMENT 'BOOL/INT/DECIMAL/STRING',
  readonly_flag   TINYINT      NOT NULL DEFAULT 0 COMMENT '1 fixed readonly',
  config_version  INT          NOT NULL DEFAULT 1,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包配置';

CREATE TABLE wallet_adjust (
  adjust_id       BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  action          VARCHAR(16)  NOT NULL,
  amount          BIGINT       NOT NULL COMMENT '最小单位',
  reason          VARCHAR(255) NOT NULL,
  status          TINYINT      NOT NULL COMMENT '1处理中 2成功 3失败',
  operator_id     BIGINT       NOT NULL,
  hold_id         BIGINT       NULL COMMENT '冻结成功后的 ADMIN_HOLD id；解冻时记录目标 hold',
  ledger_id       BIGINT       NULL,
  idem_key        VARCHAR(128) NOT NULL COMMENT '请求 Header Idempotency-Key',
  funds_idem_key  VARCHAR(128) NOT NULL COMMENT 'ADJUST:{adjust_id}',
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (adjust_id),
  UNIQUE KEY uk_adjust_idem (idem_key),
  UNIQUE KEY uk_adjust_funds_idem (funds_idem_key),
  KEY idx_user_created (user_id, created_at),
  KEY idx_operator_created (operator_id, created_at),
  KEY idx_hold_id (hold_id),
  CONSTRAINT chk_adjust_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人工调账单，只追加不删除';

CREATE TABLE wallet_exception (
  exception_id    BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  exception_type  VARCHAR(32)  NOT NULL,
  status          TINYINT      NOT NULL COMMENT '1待处理 2已处理',
  detail          VARCHAR(255) NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (exception_id),
  KEY idx_status_created (status, created_at),
  KEY idx_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常账务队列，禁止删除';

CREATE TABLE wallet_exception_action (
  action_id       BIGINT       NOT NULL,
  exception_id    BIGINT       NOT NULL,
  action          VARCHAR(32)  NOT NULL,
  reason          VARCHAR(255) NOT NULL,
  operator_id     BIGINT       NOT NULL,
  process_status  VARCHAR(32)  NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (action_id),
  UNIQUE KEY uk_exception_action (exception_id, action),
  KEY idx_exception_created (exception_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常处理记录，只追加不删除';

INSERT INTO wallet_config (config_key, config_value, value_type, readonly_flag, config_version, updated_at) VALUES
  ('wallet.meta.configVersion', '1', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('minRedeemSc', '50.00', 'DECIMAL', 0, 1, UTC_TIMESTAMP(3)),
  ('pendingRedeemMax', '1', 'INT', 0, 1, UTC_TIMESTAMP(3)),
  ('gcIntegerOnly', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('scScale', '2', 'INT', 1, 1, UTC_TIMESTAMP(3)),
  ('gcScConvertible', 'false', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('negativeBalanceForbidden', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3)),
  ('kycRequiredForRedeem', 'true', 'BOOL', 1, 1, UTC_TIMESTAMP(3));

INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES
  (7, 'wallet.config.view', UTC_TIMESTAMP(3)),
  (8, 'wallet.config.save', UTC_TIMESTAMP(3)),
  (9, 'wallet.adjust', UTC_TIMESTAMP(3)),
  (10, 'wallet.exception.view', UTC_TIMESTAMP(3)),
  (11, 'wallet.exception.process', UTC_TIMESTAMP(3));

INSERT INTO admin_role_permission (role_id, permission_id) VALUES
  (1, 7), (1, 8), (1, 9), (1, 10), (1, 11),
  (4, 7), (4, 8), (4, 9), (4, 10), (4, 11),
  (7, 7), (7, 10);
