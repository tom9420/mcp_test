-- Rollback account restriction table and list indexes. Restriction rows are dropped with the table.
ALTER TABLE user_account
  DROP INDEX idx_register_method_created,
  DROP INDEX idx_status_created;
DROP TABLE IF EXISTS user_restriction;
