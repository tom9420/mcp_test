-- Admin user query, restriction, and internal freeze permissions. Keep V6/V7 permission ids unchanged.
INSERT INTO admin_permission (permission_id, permission_code, created_at) VALUES
  (4, 'user.view', UTC_TIMESTAMP(3)),
  (5, 'user.restrict', UTC_TIMESTAMP(3)),
  (6, 'internal_freeze.view', UTC_TIMESTAMP(3));

INSERT INTO admin_role_permission (role_id, permission_id) VALUES
  (1, 4), (1, 5), (1, 6),
  (2, 4),
  (3, 4), (3, 5),
  (4, 4), (4, 6),
  (5, 4), (5, 5), (5, 6),
  (7, 4), (7, 6);
