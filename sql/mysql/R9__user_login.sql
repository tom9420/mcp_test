-- Rollback login binding and password lock tables. Keep V8 phone/email identity columns.
DROP TABLE IF EXISTS user_password_lock;
DROP TABLE IF EXISTS user_oauth_binding;
