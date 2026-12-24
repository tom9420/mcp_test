-- Account restrictions live in user_db. LOGIN/PURCHASE/WITHDRAW/GAME/REWARD share this table.
CREATE TABLE user_restriction (
  restriction_id   BIGINT       NOT NULL,
  user_id          BIGINT       NOT NULL,
  restriction_type VARCHAR(16)  NOT NULL COMMENT 'LOGIN/PURCHASE/WITHDRAW/GAME/REWARD',
  status           TINYINT      NOT NULL COMMENT '1有效 2解除',
  reason           VARCHAR(255) NOT NULL,
  remark           VARCHAR(255) NULL,
  expire_at        DATETIME(3)  NOT NULL,
  operator_id      BIGINT       NOT NULL,
  created_at       DATETIME(3)  NOT NULL,
  updated_at       DATETIME(3)  NOT NULL,
  PRIMARY KEY (restriction_id),
  UNIQUE KEY uk_user_type (user_id, restriction_type),
  KEY idx_user_status_expire (user_id, status, expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号限制';

ALTER TABLE user_account
  ADD KEY idx_status_created (status, created_at, user_id),
  ADD KEY idx_register_method_created (register_method, created_at, user_id);
