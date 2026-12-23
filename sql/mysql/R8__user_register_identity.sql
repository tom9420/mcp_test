-- Rollback public registration identity columns. Registered phone/email values are dropped with the columns.
ALTER TABLE user_account
  DROP INDEX uk_email,
  DROP INDEX uk_country_phone,
  DROP COLUMN agreement_version,
  DROP COLUMN register_method,
  DROP COLUMN email,
  DROP COLUMN phone,
  DROP COLUMN country_code;
