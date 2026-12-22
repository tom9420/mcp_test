-- run inside each wallet_xx schema
CREATE TABLE wallet_account (
  user_id         BIGINT       NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  available       BIGINT       NOT NULL DEFAULT 0,
  frozen          BIGINT       NOT NULL DEFAULT 0,
  version         BIGINT       NOT NULL DEFAULT 0,
  status          TINYINT      NOT NULL DEFAULT 1,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id, currency),
  CONSTRAINT chk_wallet_non_negative CHECK (available >= 0 AND frozen >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包账户';

CREATE TABLE wallet_idempotent (
  id              BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  idem_key        VARCHAR(128) NOT NULL,
  biz_type        VARCHAR(32)  NOT NULL,
  biz_id          VARCHAR(64)  NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  amount          BIGINT       NOT NULL,
  direction       TINYINT      NOT NULL COMMENT '1入账 2扣款 3冻结 4解冻 5零元结算',
  status          TINYINT      NOT NULL COMMENT '1处理中 2成功 3失败',
  ledger_id       BIGINT       NULL,
  result_code     VARCHAR(32)  NULL,
  reason          VARCHAR(64)  NULL COMMENT '释放原因',
  available_after BIGINT       NULL,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_idem (user_id, idem_key),
  UNIQUE KEY uk_biz (biz_type, biz_id),
  KEY idx_user_created (user_id, created_at),
  CONSTRAINT chk_idem_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包幂等单';

CREATE TABLE wallet_ledger (
  ledger_id       BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  biz_type        VARCHAR(32)  NOT NULL,
  biz_id          VARCHAR(64)  NOT NULL,
  direction       TINYINT      NOT NULL,
  amount          BIGINT       NOT NULL,
  available_after BIGINT       NOT NULL,
  frozen_after    BIGINT       NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (ledger_id),
  UNIQUE KEY uk_biz (biz_type, biz_id),
  KEY idx_user_created (user_id, created_at),
  CONSTRAINT chk_ledger_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包流水';

CREATE TABLE wallet_outbox (
  id              BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  ledger_id       BIGINT       NULL COMMENT '0 元结算可空，改用业务单号幂等',
  biz_id          VARCHAR(64)  NOT NULL,
  event_type      VARCHAR(32)  NOT NULL,
  payload_json    JSON         NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id, created_at),
  UNIQUE KEY uk_biz_event (biz_id, event_type, created_at),
  KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包出站事件，只追加，按天分区'
PARTITION BY RANGE (TO_DAYS(created_at)) (
  PARTITION p20261221 VALUES LESS THAN (TO_DAYS('2026-12-22')),
  PARTITION p20261222 VALUES LESS THAN (TO_DAYS('2026-12-23')),
  PARTITION pmax VALUES LESS THAN MAXVALUE
);

CREATE TABLE wallet_recon_diff (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  recon_date      DATE         NOT NULL,
  user_id         BIGINT       NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  account_amount  BIGINT       NOT NULL,
  ledger_amount   BIGINT       NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_date_user_ccy (recon_date, user_id, currency)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对账差异';

CREATE TABLE vendor_session (
  session_id      VARCHAR(64)  NOT NULL,
  vendor_code     VARCHAR(32)  NOT NULL,
  user_id         BIGINT       NOT NULL,
  game_id         BIGINT       NOT NULL,
  currency        VARCHAR(16)  NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1,
  expire_at       DATETIME(3)  NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (session_id),
  KEY idx_user_created (user_id, created_at),
  KEY idx_expire_at (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方游戏会话';

CREATE TABLE vendor_tx_order (
  tx_order_id     BIGINT       NOT NULL,
  vendor_code     VARCHAR(32)  NOT NULL,
  vendor_tx_id    VARCHAR(64)  NOT NULL,
  vendor_round_id VARCHAR(64)  NULL,
  user_id         BIGINT       NOT NULL,
  game_id         BIGINT       NOT NULL,
  action          VARCHAR(16)  NOT NULL COMMENT 'BET/PAYOUT/CANCEL/ROLLBACK',
  currency        VARCHAR(16)  NOT NULL,
  amount          BIGINT       NOT NULL,
  status          TINYINT      NOT NULL COMMENT '1处理中 2成功 3失败 4取消占位',
  wallet_ledger_id BIGINT      NULL,
  ref_vendor_tx_id VARCHAR(64) NULL COMMENT '仅 CANCEL/ROLLBACK 填写，指向原 Bet；BET/PAYOUT 必须为 NULL',
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (tx_order_id),
  UNIQUE KEY uk_vendor_tx (vendor_code, vendor_tx_id),
  UNIQUE KEY uk_cancel_ref (vendor_code, ref_vendor_tx_id, action),
  KEY idx_user_created (user_id, created_at),
  KEY idx_round_action (vendor_code, vendor_round_id, action),
  CONSTRAINT chk_vendor_amount CHECK (amount >= 0),
  CONSTRAINT chk_vendor_ref CHECK (
    (action IN ('CANCEL', 'ROLLBACK') AND ref_vendor_tx_id IS NOT NULL)
    OR (action IN ('BET', 'PAYOUT') AND ref_vendor_tx_id IS NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方资金回调单';

CREATE TABLE game_settle_order (
  settle_id       BIGINT       NOT NULL,
  tx_order_id     BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  vendor_round_id VARCHAR(64)  NULL,
  settle_type     VARCHAR(32)  NOT NULL COMMENT 'BET/PAYOUT/CANCEL',
  amount          BIGINT       NOT NULL,
  status          TINYINT      NOT NULL,
  wallet_ledger_id BIGINT      NULL,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (settle_id),
  UNIQUE KEY uk_tx_order (tx_order_id),
  KEY idx_round_type (vendor_round_id, settle_type),
  KEY idx_user_created (user_id, created_at),
  CONSTRAINT chk_settle_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游戏结算单，一局可多笔派彩';

CREATE TABLE activity_progress (
  user_id         BIGINT       NOT NULL,
  campaign_id     BIGINT       NOT NULL,
  progress_value  BIGINT       NOT NULL DEFAULT 0,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (user_id, campaign_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动进度';

CREATE TABLE activity_reward_order (
  reward_id       BIGINT       NOT NULL,
  campaign_id     BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  reward_seq      INT          NOT NULL DEFAULT 1,
  amount          BIGINT       NOT NULL,
  status          TINYINT      NOT NULL,
  wallet_ledger_id BIGINT      NULL,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (reward_id),
  UNIQUE KEY uk_campaign_user_seq (campaign_id, user_id, reward_seq),
  KEY idx_user_created (user_id, created_at),
  CONSTRAINT chk_reward_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动领奖单';

CREATE TABLE mq_consume_log (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  consumer_group  VARCHAR(64)  NOT NULL,
  topic           VARCHAR(128) NOT NULL,
  msg_key         VARCHAR(128) NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_group_topic_key (consumer_group, topic, msg_key),
  KEY idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消费幂等';
