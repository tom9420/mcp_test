DELETE FROM admin_role_permission WHERE permission_id IN (7, 8, 9, 10, 11);
DELETE FROM admin_permission WHERE permission_id IN (7, 8, 9, 10, 11);
DROP TABLE wallet_exception_action;
DROP TABLE wallet_exception;
DROP TABLE wallet_adjust;
DROP TABLE wallet_config;
