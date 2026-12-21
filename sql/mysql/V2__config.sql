-- config database
CREATE TABLE shard_route (
  logical_db      VARCHAR(16)  NOT NULL COMMENT 'wallet_00 .. wallet_63',
  shard_id        INT          NOT NULL,
  primary_id      VARCHAR(32)  NOT NULL COMMENT '物理主库标识',
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (logical_db),
  UNIQUE KEY uk_shard_id (shard_id),
  KEY idx_primary_id (primary_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='逻辑库到物理主库映射';

CREATE TABLE vendor_provider (
  vendor_code     VARCHAR(32)  NOT NULL,
  vendor_name     VARCHAR(64)  NOT NULL,
  wallet_mode     VARCHAR(16)  NOT NULL COMMENT 'SEAMLESS',
  status          TINYINT      NOT NULL DEFAULT 1,
  sign_type       VARCHAR(16)  NOT NULL COMMENT 'HMAC/RSA',
  config_json     JSON         NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (vendor_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方游戏厂商';

CREATE TABLE game_catalog (
  game_id         BIGINT       NOT NULL,
  vendor_code     VARCHAR(32)  NOT NULL,
  game_code       VARCHAR(64)  NOT NULL,
  game_name       VARCHAR(128) NOT NULL,
  status          TINYINT      NOT NULL DEFAULT 1,
  config_version  INT          NOT NULL DEFAULT 1,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (game_id),
  UNIQUE KEY uk_vendor_game (vendor_code, game_code),
  KEY idx_vendor_status (vendor_code, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方游戏目录';

CREATE TABLE activity_campaign (
  campaign_id     BIGINT       NOT NULL,
  campaign_code   VARCHAR(64)  NOT NULL,
  status          TINYINT      NOT NULL,
  start_at        DATETIME(3)  NOT NULL,
  end_at          DATETIME(3)  NOT NULL,
  reward_amount   BIGINT       NOT NULL DEFAULT 0,
  stock_remain    BIGINT       NOT NULL DEFAULT 0,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (campaign_id),
  UNIQUE KEY uk_campaign_code (campaign_code),
  CONSTRAINT chk_stock_non_negative CHECK (stock_remain >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动配置与库存';

CREATE TABLE risk_rule (
  rule_id         BIGINT       NOT NULL,
  rule_code       VARCHAR(64)  NOT NULL,
  scene           VARCHAR(32)  NOT NULL,
  action          VARCHAR(16)  NOT NULL,
  priority        INT          NOT NULL DEFAULT 100,
  enabled         TINYINT      NOT NULL DEFAULT 1,
  expr_json       JSON         NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (rule_id),
  UNIQUE KEY uk_rule_code (rule_code),
  KEY idx_scene_enabled (scene, enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控规则';

CREATE TABLE risk_blocklist (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  list_type       VARCHAR(16)  NOT NULL,
  list_value      VARCHAR(128) NOT NULL,
  reason          VARCHAR(255) NULL,
  expire_at       DATETIME(3)  NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_type_value (list_type, list_value),
  KEY idx_expire_at (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控名单';

CREATE TABLE ad_campaign (
  ad_campaign_id  BIGINT       NOT NULL,
  campaign_code   VARCHAR(64)  NOT NULL,
  status          TINYINT      NOT NULL,
  start_at        DATETIME(3)  NOT NULL,
  end_at          DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (ad_campaign_id),
  UNIQUE KEY uk_ad_campaign_code (campaign_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告投放';

CREATE TABLE ad_placement (
  placement_id    BIGINT       NOT NULL,
  placement_code  VARCHAR(64)  NOT NULL,
  ad_campaign_id  BIGINT       NOT NULL,
  status          TINYINT      NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (placement_id),
  UNIQUE KEY uk_placement_code (placement_code),
  KEY idx_ad_campaign (ad_campaign_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告位';

CREATE TABLE ad_conversion (
  conversion_id   BIGINT       NOT NULL,
  click_id        VARCHAR(64)  NOT NULL,
  user_id         BIGINT       NULL,
  ad_campaign_id  BIGINT       NOT NULL,
  event_type      VARCHAR(32)  NOT NULL,
  attributed_at   DATETIME(3)  NOT NULL,
  created_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (conversion_id),
  UNIQUE KEY uk_click_event (click_id, event_type),
  KEY idx_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告转化';

CREATE TABLE analytics_event_dict (
  event_name      VARCHAR(64)  NOT NULL,
  event_desc      VARCHAR(255) NOT NULL,
  enabled         TINYINT      NOT NULL DEFAULT 1,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (event_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行为事件字典';

CREATE TABLE analytics_daily_agg (
  stat_date       DATE         NOT NULL,
  event_name      VARCHAR(64)  NOT NULL,
  dim_key         VARCHAR(64)  NOT NULL DEFAULT '',
  pv              BIGINT       NOT NULL DEFAULT 0,
  uv              BIGINT       NOT NULL DEFAULT 0,
  updated_at      DATETIME(3)  NOT NULL,
  PRIMARY KEY (stat_date, event_name, dim_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行为日汇总';
