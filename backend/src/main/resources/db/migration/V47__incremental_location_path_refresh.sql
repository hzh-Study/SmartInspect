CREATE OR REPLACE FUNCTION refresh_facility_location_path() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE tenant VARCHAR;
BEGIN
    tenant := CASE WHEN TG_OP='DELETE' THEN OLD.enterprise_code ELSE NEW.enterprise_code END;
    IF TG_OP='INSERT' THEN
        -- The BEFORE trigger already seeded the new node and its ancestors.
        RETURN NEW;
    ELSIF TG_OP='DELETE' THEN
        DELETE FROM facility_location_path
        WHERE enterprise_code=tenant AND (ancestor_id=OLD.id OR descendant_id=OLD.id);
        RETURN OLD;
    END IF;

    DELETE FROM facility_location_path WHERE enterprise_code=tenant;
    WITH RECURSIVE paths(enterprise_code, ancestor_id, descendant_id, parent_id) AS (
        SELECT enterprise_code, id, id, parent_id FROM facility_location WHERE enterprise_code=tenant
        UNION ALL
        SELECT p.enterprise_code, parent.id, p.descendant_id, parent.parent_id
        FROM paths p JOIN facility_location parent ON parent.enterprise_code=p.enterprise_code AND parent.id=p.parent_id
    )
    INSERT INTO facility_location_path(enterprise_code, ancestor_id, descendant_id)
    SELECT enterprise_code, ancestor_id, descendant_id FROM paths;
    RETURN NEW;
END;
$$;
