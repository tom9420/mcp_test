-- Rollback Oracle public registration identity. Phone/email values are dropped with the columns.
DROP INDEX uk_email;
DROP INDEX uk_country_phone;

ALTER TABLE user_account DROP (
  agreement_version,
  register_method,
  email,
  phone,
  country_code
);
