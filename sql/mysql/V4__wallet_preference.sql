-- run inside each wallet_xx schema
CREATE TABLE wallet_preference (
  user_id           BIGINT       NOT NULL,
  current_currency  VARCHAR(16)  NOT NULL DEFAULT 'GC',
  updated_at        DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包当前币种，切换不兑换';
