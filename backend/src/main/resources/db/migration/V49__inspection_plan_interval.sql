ALTER TABLE inspection_plan ALTER COLUMN frequency TYPE VARCHAR(20);
ALTER TABLE inspection_plan ADD COLUMN recurrence_interval INTEGER NOT NULL DEFAULT 1 CHECK (recurrence_interval > 0);
