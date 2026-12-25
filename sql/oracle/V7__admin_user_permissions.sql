-- Oracle companion for admin user permissions. Runtime in this repo remains MySQL.
INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES (4, 'user.view', SYSTIMESTAMP);
INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES (5, 'user.restrict', SYSTIMESTAMP);
INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES (6, 'internal_freeze.view', SYSTIMESTAMP);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 4);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 5);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (1, 6);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (2, 4);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (3, 4);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (3, 5);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 4);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (4, 6);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (5, 4);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (5, 5);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (5, 6);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (7, 4);
INSERT INTO admin_role_permission (role_id, permission_id) VALUES (7, 6);
