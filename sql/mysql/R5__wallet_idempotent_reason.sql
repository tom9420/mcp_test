-- Rollback for wallet_idempotent.reason. Run inside each wallet_xx schema.
ALTER TABLE wallet_idempotent DROP COLUMN reason;
