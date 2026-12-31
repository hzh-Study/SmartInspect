ALTER TABLE repair_order ADD COLUMN priority VARCHAR(10) NOT NULL DEFAULT 'NORMAL';
ALTER TABLE repair_order ADD COLUMN response_due_at TIMESTAMPTZ;
ALTER TABLE repair_order ADD COLUMN completion_due_at TIMESTAMPTZ;
ALTER TABLE repair_order ADD CONSTRAINT repair_priority_valid CHECK (priority IN ('LOW','NORMAL','HIGH'));
ALTER TABLE repair_order ADD CONSTRAINT repair_targets_ordered CHECK (response_due_at IS NULL OR completion_due_at IS NULL OR response_due_at <= completion_due_at);
