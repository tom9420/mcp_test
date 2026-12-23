-- admin RBAC tables live in config_db, separate from C-end user_db
CREATE TABLE admin_role (
  role_id         BIGINT       NOT NULL,
  role_code       VARCHAR(32)  NOT NULL,
  role_name       VARCHAR(64)  NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 2停用',
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (role_id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台角色';

CREATE TABLE admin_permission (
  permission_id   BIGINT       NOT NULL,
  permission_code VARCHAR(64)  NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (permission_id),
  UNIQUE KEY uk_permission_code (permission_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台权限';

CREATE TABLE admin_role_permission (
  role_id         BIGINT       NOT NULL,
  permission_id   BIGINT       NOT NULL,
  PRIMARY KEY (role_id, permission_id),
  KEY idx_permission_id (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台角色权限';

CREATE TABLE admin_operator (
  operator_id     BIGINT       NOT NULL,
  login_name      VARCHAR(64)  NOT NULL,
  password_hash   VARCHAR(255) NOT NULL,
  password_algo   VARCHAR(32)  NOT NULL DEFAULT 'argon2id',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 2停用',
  failed_count    INT          NOT NULL DEFAULT 0,
  locked_until    DATETIME(3)  NULL,
  token_version   INT          NOT NULL DEFAULT 1,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (operator_id),
  UNIQUE KEY uk_login_name (login_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作员';

CREATE TABLE admin_operator_role (
  operator_id     BIGINT       NOT NULL,
  role_id         BIGINT       NOT NULL,
  PRIMARY KEY (operator_id),
  KEY idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作员角色';

CREATE TABLE admin_audit_log (
  audit_id        BIGINT       NOT NULL,
  operator_id     BIGINT       NOT NULL,
  action          VARCHAR(64)  NOT NULL,
  reason          VARCHAR(255) NOT NULL,
  before_value    TEXT         NOT NULL,
  after_value     TEXT         NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (audit_id),
  KEY idx_operator_created (operator_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台审计日志';

INSERT INTO admin_role (role_id, role_code, role_name, status, created_at, updated_at) VALUES
  (1, 'SUPER_ADMIN', 'super admin', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
  (2, 'OPERATIONS', 'operations', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
  (3, 'CUSTOMER_SERVICE', 'customer service', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
  (4, 'FINANCE', 'finance', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
  (5, 'RISK', 'risk', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
  (6, 'CHANNEL_OPERATIONS', 'channel operations', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3)),
  (7, 'READONLY_AUDIT', 'read-only audit', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3));

INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES
  (1, 'admin.session', UTC_TIMESTAMP(3)),
  (2, 'permission.role.save', UTC_TIMESTAMP(3));

INSERT INTO admin_role_permission (role_id, permission_id) VALUES
  (1, 1), (1, 2),
  (2, 1),
  (3, 1),
  (4, 1),
  (5, 1),
  (6, 1),
  (7, 1);
