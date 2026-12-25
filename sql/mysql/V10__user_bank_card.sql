-- User bank card binding and replace requests. One card per user. No global account uniqueness.
CREATE TABLE user_bank_card (
  bank_card_id     BIGINT        NOT NULL,
  user_id          BIGINT        NOT NULL,
  holder_cipher    VARCHAR(512)  NOT NULL,
  holder_masked    VARCHAR(64)   NOT NULL,
  bank_name        VARCHAR(64)   NOT NULL,
  routing_cipher   VARCHAR(512)  NOT NULL,
  routing_last4    CHAR(4)       NOT NULL,
  account_cipher   VARCHAR(512)  NOT NULL,
  account_last4    CHAR(4)       NOT NULL,
  created_at       DATETIME(3)   NOT NULL,
  updated_at       DATETIME(3)   NOT NULL,
  PRIMARY KEY (bank_card_id),
  UNIQUE KEY uk_user_bank_card_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户当前绑定银行卡，单用户一张';

CREATE TABLE user_bank_card_replace (
  replace_id       BIGINT        NOT NULL,
  user_id          BIGINT        NOT NULL,
  bank_card_id     BIGINT        NOT NULL,
  reason           VARCHAR(200)  NOT NULL,
  status           VARCHAR(16)   NOT NULL COMMENT 'REVIEWING',
  pending_user_id  BIGINT        NULL COMMENT 'REVIEWING 时等于 user_id，否则 NULL',
  created_at       DATETIME(3)   NOT NULL,
  updated_at       DATETIME(3)   NOT NULL,
  PRIMARY KEY (replace_id),
  UNIQUE KEY uk_replace_pending_user (pending_user_id),
  KEY idx_replace_user_created (user_id, created_at),
  KEY idx_replace_card (bank_card_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='银行卡更换申请';
