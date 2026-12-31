ALTER TABLE repair_order ADD COLUMN rating_score INTEGER CHECK (rating_score BETWEEN 1 AND 5);
ALTER TABLE repair_order ADD COLUMN rating_comment VARCHAR(500);
ALTER TABLE repair_order ADD COLUMN rated_at TIMESTAMPTZ;
