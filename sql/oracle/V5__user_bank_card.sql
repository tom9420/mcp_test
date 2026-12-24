-- Oracle companion for user bank card binding. Runtime in this repo remains MySQL.
-- Blank values must be stored as NULL. Do not use empty string placeholders.
CREATE TABLE user_bank_card (
  bank_card_id     NUMBER(19)     NOT NULL,
  user_id          NUMBER(19)     NOT NULL,
  holder_cipher    VARCHAR2(512)  NOT NULL,
  holder_masked    VARCHAR2(64)   NOT NULL,
  bank_name        VARCHAR2(64)   NOT NULL,
  routing_cipher   VARCHAR2(512)  NOT NULL,
  routing_last4    CHAR(4)        NOT NULL,
  account_cipher   VARCHAR2(512)  NOT NULL,
  account_last4    CHAR(4)        NOT NULL,
  created_at       TIMESTAMP(3)   NOT NULL,
  updated_at       TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_user_bank_card PRIMARY KEY (bank_card_id)
);

CREATE UNIQUE INDEX uk_user_bank_card_user ON user_bank_card (user_id);

CREATE TABLE user_bank_card_replace (
  replace_id       NUMBER(19)     NOT NULL,
  user_id          NUMBER(19)     NOT NULL,
  bank_card_id     NUMBER(19)     NOT NULL,
  reason           VARCHAR2(200)  NOT NULL,
  status           VARCHAR2(16)   NOT NULL,
  pending_user_id  NUMBER(19)     NULL,
  created_at       TIMESTAMP(3)   NOT NULL,
  updated_at       TIMESTAMP(3)   NOT NULL,
  CONSTRAINT pk_user_bank_card_replace PRIMARY KEY (replace_id)
);

CREATE UNIQUE INDEX uk_replace_pending_user ON user_bank_card_replace (pending_user_id);
CREATE INDEX idx_replace_user_created ON user_bank_card_replace (user_id, created_at);
CREATE INDEX idx_replace_card ON user_bank_card_replace (bank_card_id);
