-- Add release reason to existing wallet_idempotent tables. Run inside each wallet_xx schema.
ALTER TABLE wallet_idempotent
  ADD COLUMN reason VARCHAR(64) NULL COMMENT '释放原因' AFTER result_code;
