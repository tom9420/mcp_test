-- Oracle rollback companion for admin RBAC. Runtime in this repo remains MySQL.
CREATE TABLE admin_role (
  role_id         NUMBER(19)     NOT NULL,
  role_code       VARCHAR2(32)   NOT NULL,
  role_name       VARCHAR2(64)   NOT NULL,
  status          NUMBER(3)      DEFAULT 1 NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  updated_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_admin_role PRIMARY KEY (role_id),
  CONSTRAINT uk_admin_role_code UNIQUE (role_code)
);

CREATE TABLE admin_permission (
  permission_id   NUMBER(19)     NOT NULL,
  permission_code VARCHAR2(64)   NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_admin_permission PRIMARY KEY (permission_id),
  CONSTRAINT uk_admin_permission_code UNIQUE (permission_code)
);

CREATE TABLE admin_role_permission (
  role_id         NUMBER(19)     NOT NULL,
  permission_id   NUMBER(19)     NOT NULL,
  CONSTRAINT pk_admin_role_permission PRIMARY KEY (role_id, permission_id)
);
CREATE INDEX idx_admin_rp_permission ON admin_role_permission (permission_id);

CREATE TABLE admin_operator (
  operator_id     NUMBER(19)     NOT NULL,
  login_name      VARCHAR2(64)   NOT NULL,
  password_hash   VARCHAR2(255)  NOT NULL,
  password_algo   VARCHAR2(32)   DEFAULT 'argon2id' NOT NULL,
  status          NUMBER(3)      DEFAULT 1 NOT NULL,
  failed_count    NUMBER(10)     DEFAULT 0 NOT NULL,
  locked_until    TIMESTAMP(3)   NULL,
  token_version   NUMBER(10)     DEFAULT 1 NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  updated_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_admin_operator PRIMARY KEY (operator_id),
  CONSTRAINT uk_admin_operator_login UNIQUE (login_name)
);

CREATE TABLE admin_operator_role (
  operator_id     NUMBER(19)     NOT NULL,
  role_id         NUMBER(19)     NOT NULL,
  CONSTRAINT pk_admin_operator_role PRIMARY KEY (operator_id)
);
CREATE INDEX idx_admin_operator_role ON admin_operator_role (role_id);

CREATE TABLE admin_audit_log (
  audit_id        NUMBER(19)     NOT NULL,
  operator_id     NUMBER(19)     NOT NULL,
  action          VARCHAR2(64)   NOT NULL,
  reason          VARCHAR2(255)  NOT NULL,
  before_value    CLOB           NOT NULL,
  after_value     CLOB           NOT NULL,
  created_at      TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_admin_audit_log PRIMARY KEY (audit_id)
);
CREATE INDEX idx_admin_audit_operator ON admin_audit_log (operator_id, created_at);
