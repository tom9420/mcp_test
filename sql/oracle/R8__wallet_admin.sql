DELETE FROM admin_role_permission WHERE permission_id IN (4, 5, 6, 7, 8);
DELETE FROM admin_permission WHERE permission_id IN (4, 5, 6, 7, 8);
DROP TABLE wallet_exception_action;
DROP TABLE wallet_exception;
DROP TABLE wallet_adjust;
DROP TABLE wallet_config;
