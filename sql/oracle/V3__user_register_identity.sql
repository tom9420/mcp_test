-- Oracle companion for public registration identity. Runtime in this repo remains MySQL.
-- Blank values must be stored as NULL. Do not use empty string placeholders.
ALTER TABLE user_account ADD (
  country_code VARCHAR2(8) NULL,
  phone VARCHAR2(20) NULL,
  email VARCHAR2(128) NULL,
  register_method VARCHAR2(16) DEFAULT 'INTERNAL' NOT NULL,
  agreement_version VARCHAR2(64) NULL
);

CREATE UNIQUE INDEX uk_country_phone ON user_account (country_code, phone);
CREATE UNIQUE INDEX uk_email ON user_account (email);
