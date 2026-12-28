ALTER TABLE department ADD COLUMN is_default BOOLEAN NOT NULL DEFAULT FALSE;
CREATE UNIQUE INDEX ux_default_department ON department(enterprise_code) WHERE is_default;
INSERT INTO department(enterprise_code, name, is_default)
SELECT code, '默认部门', TRUE FROM enterprise;
UPDATE app_user u SET department_id=d.id FROM department d
WHERE d.enterprise_code=u.enterprise_code AND d.is_default AND u.department_id IS NULL;
ALTER TABLE app_user ALTER COLUMN department_id SET NOT NULL;

CREATE FUNCTION create_default_department() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  INSERT INTO department(enterprise_code, name, is_default) VALUES (NEW.code, '默认部门', TRUE);
  RETURN NEW;
END $$;
CREATE TRIGGER enterprise_default_department AFTER INSERT ON enterprise FOR EACH ROW EXECUTE FUNCTION create_default_department();

CREATE FUNCTION assign_default_department() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NEW.department_id IS NULL THEN
    SELECT id INTO NEW.department_id FROM department WHERE enterprise_code=NEW.enterprise_code AND is_default;
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER app_user_default_department BEFORE INSERT ON app_user FOR EACH ROW EXECUTE FUNCTION assign_default_department();
