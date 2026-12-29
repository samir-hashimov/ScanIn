ALTER TABLE users
    ADD COLUMN IF NOT EXISTS activation_code VARCHAR(32);

CREATE UNIQUE INDEX IF NOT EXISTS uk_users_activation_code
    ON users (activation_code)
    WHERE activation_code IS NOT NULL;

ALTER TABLE office_config
    ADD COLUMN IF NOT EXISTS employee_sync_requested BOOLEAN NOT NULL DEFAULT TRUE;
