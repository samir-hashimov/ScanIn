WITH ranked AS (
    SELECT id,
           ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY started_at DESC NULLS LAST, id DESC) AS position
    FROM employee_tasks
    WHERE status = 'IN_PROGRESS'
)
UPDATE employee_tasks t
SET status = 'PAUSED',
    paused_at = COALESCE(t.last_resumed_at, CURRENT_TIMESTAMP),
    spent_minutes = COALESCE(t.spent_minutes, 0) +
                    CASE WHEN t.last_resumed_at IS NULL THEN 0
                         ELSE GREATEST(0, FLOOR(EXTRACT(EPOCH FROM CURRENT_TIMESTAMP - t.last_resumed_at) / 60))::INTEGER
                    END,
    last_resumed_at = NULL
FROM ranked r
WHERE r.id = t.id AND r.position > 1;

WITH ranked AS (
    SELECT id,
           ROW_NUMBER() OVER (PARTITION BY external_1c_id ORDER BY id) AS position
    FROM employee_tasks
    WHERE external_1c_id IS NOT NULL AND BTRIM(external_1c_id) <> ''
)
UPDATE employee_tasks t
SET external_1c_id = NULL
FROM ranked r
WHERE r.id = t.id AND r.position > 1;

CREATE UNIQUE INDEX IF NOT EXISTS uk_employee_tasks_external_1c_id
    ON employee_tasks (external_1c_id)
    WHERE external_1c_id IS NOT NULL AND BTRIM(external_1c_id) <> '';

CREATE UNIQUE INDEX IF NOT EXISTS uk_employee_tasks_one_active_per_user
    ON employee_tasks (user_id)
    WHERE status = 'IN_PROGRESS';

CREATE INDEX IF NOT EXISTS ix_attendances_work_date_check_in
    ON attendances (work_date, check_in_time);

CREATE INDEX IF NOT EXISTS ix_employee_tasks_user_deadline
    ON employee_tasks (user_id, deadline);

ALTER TABLE attendances DROP CONSTRAINT IF EXISTS fk_attendance_user;
ALTER TABLE attendances
    ADD CONSTRAINT fk_attendance_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT;

ALTER TABLE employee_tasks DROP CONSTRAINT IF EXISTS fk_employee_tasks_user;
ALTER TABLE employee_tasks
    ADD CONSTRAINT fk_employee_tasks_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT;
