CREATE TABLE repair_work_material (
    work_id BIGINT NOT NULL REFERENCES repair_work(id) ON DELETE CASCADE,
    material_order INTEGER NOT NULL,
    kind VARCHAR(16) NOT NULL CHECK (kind IN ('PART','CONSUMABLE')),
    name VARCHAR(120) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit VARCHAR(20) NOT NULL,
    enterprise_code VARCHAR(64) NOT NULL DEFAULT 'default',
    PRIMARY KEY (work_id, material_order)
);
CREATE TRIGGER tenant_insert_context BEFORE INSERT ON repair_work_material FOR EACH ROW EXECUTE FUNCTION set_enterprise_context();
ALTER TABLE repair_work_material ENABLE ROW LEVEL SECURITY;
ALTER TABLE repair_work_material FORCE ROW LEVEL SECURITY;
CREATE POLICY material_scope ON repair_work_material
    USING (enterprise_code = COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
       AND EXISTS (SELECT 1 FROM repair_work w WHERE w.id = work_id))
    WITH CHECK (enterprise_code = COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
       AND EXISTS (SELECT 1 FROM repair_work w WHERE w.id = work_id));
