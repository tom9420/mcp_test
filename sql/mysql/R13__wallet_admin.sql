DELETE FROM admin_role_permission WHERE permission_id IN (7, 8, 9, 10, 11);
DELETE FROM admin_permission WHERE permission_id IN (7, 8, 9, 10, 11);
DROP TABLE IF EXISTS wallet_exception_action;
DROP TABLE IF EXISTS wallet_exception;
DROP TABLE IF EXISTS wallet_adjust;
DROP TABLE IF EXISTS wallet_config;
