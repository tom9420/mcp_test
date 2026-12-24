DELETE FROM admin_role_permission WHERE permission_id IN (4, 5, 6, 7, 8);
DELETE FROM admin_permission WHERE permission_id IN (4, 5, 6, 7, 8);
DROP TABLE IF EXISTS wallet_exception_action;
DROP TABLE IF EXISTS wallet_exception;
DROP TABLE IF EXISTS wallet_adjust;
DROP TABLE IF EXISTS wallet_config;
