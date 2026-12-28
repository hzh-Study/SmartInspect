CREATE FUNCTION seed_facility_location_path() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO facility_location_path(enterprise_code, ancestor_id, descendant_id)
    VALUES (NEW.enterprise_code, NEW.id, NEW.id);
    IF NEW.parent_id IS NOT NULL THEN
        INSERT INTO facility_location_path(enterprise_code, ancestor_id, descendant_id)
        SELECT NEW.enterprise_code, ancestor_id, NEW.id
        FROM facility_location_path
        WHERE enterprise_code=NEW.enterprise_code AND descendant_id=NEW.parent_id;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER zz_seed_facility_location_path
BEFORE INSERT ON facility_location
FOR EACH ROW EXECUTE FUNCTION seed_facility_location_path();
