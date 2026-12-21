-- user database only
CREATE TABLE user_account (
  user_id         BIGINT       NOT NULL,
  login_name      VARCHAR(64)  NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 2冻结 3注销',
  register_ip     VARCHAR(64)  NULL,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_login_name (login_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户账号';

CREATE TABLE user_credential (
  user_id         BIGINT       NOT NULL,
  password_hash   VARCHAR(255) NOT NULL,
  password_algo   VARCHAR(32)  NOT NULL DEFAULT 'argon2id',
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户凭证';

CREATE TABLE user_profile (
  user_id         BIGINT       NOT NULL,
  nickname        VARCHAR(64)  NULL,
  avatar_url      VARCHAR(255) NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户资料';

CREATE TABLE user_device (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  user_id         BIGINT       NOT NULL,
  device_id       VARCHAR(128) NOT NULL,
  platform        VARCHAR(32)  NOT NULL,
  last_login_at   DATETIME(3)  NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_device (user_id, device_id),
  KEY idx_device_id (device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户设备';

CREATE TABLE user_refresh_token (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  user_id         BIGINT       NOT NULL,
  token_hash      CHAR(64)     NOT NULL,
  device_id       VARCHAR(128) NOT NULL,
  expires_at      DATETIME(3)  NOT NULL,
  revoked_at      DATETIME(3)  NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_token_hash (token_hash),
  KEY idx_user_device (user_id, device_id),
  KEY idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='刷新令牌';
