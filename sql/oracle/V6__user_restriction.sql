-- Oracle companion for account restrictions. Runtime in this repo remains MySQL.
-- Blank values must be stored as NULL. Do not use empty string placeholders.
CREATE TABLE user_restriction (
  restriction_id   NUMBER(19)     NOT NULL,
  user_id          NUMBER(19)     NOT NULL,
  restriction_type VARCHAR2(16)   NOT NULL,
  status           NUMBER(3)      NOT NULL,
  reason           VARCHAR2(255)  NOT NULL,
  remark           VARCHAR2(255)  NULL,
  expire_at        TIMESTAMP(3)   NOT NULL,
  operator_id      NUMBER(19)     NOT NULL,
  created_at       TIMESTAMP(3)   NOT NULL,
  updated_at       TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_user_restriction PRIMARY KEY (restriction_id),
  CONSTRAINT uk_user_restriction_type UNIQUE (user_id, restriction_type)
);
CREATE INDEX idx_user_restr_status_exp ON user_restriction (user_id, status, expire_at);
CREATE INDEX idx_user_status_created ON user_account (status, created_at, user_id);
CREATE INDEX idx_user_reg_method_created ON user_account (register_method, created_at, user_id);
