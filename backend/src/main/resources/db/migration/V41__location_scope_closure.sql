CREATE TABLE facility_location_path (
    enterprise_code VARCHAR(64) NOT NULL REFERENCES enterprise(code),
    ancestor_id BIGINT NOT NULL,
    descendant_id BIGINT NOT NULL,
    PRIMARY KEY (enterprise_code, ancestor_id, descendant_id)
);

WITH RECURSIVE paths(enterprise_code, ancestor_id, descendant_id, parent_id) AS (
    SELECT enterprise_code, id, id, parent_id FROM facility_location
    UNION ALL
    SELECT p.enterprise_code, parent.id, p.descendant_id, parent.parent_id
    FROM paths p JOIN facility_location parent ON parent.enterprise_code=p.enterprise_code AND parent.id=p.parent_id
)
INSERT INTO facility_location_path(enterprise_code, ancestor_id, descendant_id)
SELECT enterprise_code, ancestor_id, descendant_id FROM paths;

ALTER TABLE facility_location_path ENABLE ROW LEVEL SECURITY;
ALTER TABLE facility_location_path FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON facility_location_path
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default'))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default'));

CREATE OR REPLACE FUNCTION location_contains(tenant VARCHAR, granted BIGINT, target BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT EXISTS (SELECT 1 FROM facility_location_path p
        WHERE p.enterprise_code=tenant AND p.ancestor_id=granted AND p.descendant_id=target)
$$;

CREATE FUNCTION refresh_facility_location_path() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE tenant VARCHAR;
BEGIN
    tenant := CASE WHEN TG_OP='DELETE' THEN OLD.enterprise_code ELSE NEW.enterprise_code END;
    DELETE FROM facility_location_path WHERE enterprise_code=tenant;
    WITH RECURSIVE paths(enterprise_code, ancestor_id, descendant_id, parent_id) AS (
        SELECT enterprise_code, id, id, parent_id FROM facility_location WHERE enterprise_code=tenant
        UNION ALL
        SELECT p.enterprise_code, parent.id, p.descendant_id, parent.parent_id
        FROM paths p JOIN facility_location parent ON parent.enterprise_code=p.enterprise_code AND parent.id=p.parent_id
    )
    INSERT INTO facility_location_path(enterprise_code, ancestor_id, descendant_id)
    SELECT enterprise_code, ancestor_id, descendant_id FROM paths;
    IF TG_OP='DELETE' THEN RETURN OLD; END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER facility_location_path_refresh
AFTER INSERT OR UPDATE OR DELETE ON facility_location
FOR EACH ROW EXECUTE FUNCTION refresh_facility_location_path();
