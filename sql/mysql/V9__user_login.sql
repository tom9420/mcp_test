-- Login binding, password lock, and device upsert. Reuse V8 phone/email unique keys.
CREATE TABLE user_oauth_binding (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  user_id           BIGINT       NOT NULL,
  provider          VARCHAR(16)  NOT NULL COMMENT 'GOOGLE/FACEBOOK/X/TIKTOK/APPLE',
  provider_user_id  VARCHAR(128) NOT NULL,
  created_at        DATETIME(3)  NOT NULL,
  updated_at        DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_provider_uid (provider, provider_user_id),
  UNIQUE KEY uk_user_provider (user_id, provider),
  KEY idx_oauth_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方登录绑定';

CREATE TABLE user_password_lock (
  user_id              BIGINT       NOT NULL,
  fail_count           INT          NOT NULL DEFAULT 0,
  locked_until         DATETIME(3)  NULL,
  utc_day              DATE         NOT NULL,
  unlock_cycle_count   INT          NOT NULL DEFAULT 0,
  updated_at           DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邮箱密码登录失败锁定';
