-- Public phone/email registration identity. Keep uk_login_name for internal create.
ALTER TABLE user_account
  ADD COLUMN country_code VARCHAR(8) NULL COMMENT '规范化国家码' AFTER login_name,
  ADD COLUMN phone VARCHAR(20) NULL COMMENT '规范化手机号' AFTER country_code,
  ADD COLUMN email VARCHAR(128) NULL COMMENT '小写邮箱' AFTER phone,
  ADD COLUMN register_method VARCHAR(16) NOT NULL DEFAULT 'INTERNAL' COMMENT 'PHONE/EMAIL/INTERNAL' AFTER email,
  ADD COLUMN agreement_version VARCHAR(64) NULL COMMENT '注册时协议版本' AFTER register_method,
  ADD UNIQUE KEY uk_country_phone (country_code, phone),
  ADD UNIQUE KEY uk_email (email);
