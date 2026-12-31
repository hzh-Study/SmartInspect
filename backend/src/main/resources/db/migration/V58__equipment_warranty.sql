ALTER TABLE equipment ADD COLUMN warranty_provider VARCHAR(160);
ALTER TABLE equipment ADD COLUMN warranty_expires_on DATE;
ALTER TABLE equipment ADD COLUMN warranty_notes VARCHAR(1000);
