ALTER TABLE users
    ADD COLUMN IF NOT EXISTS activation_code_expires_at TIMESTAMP;
