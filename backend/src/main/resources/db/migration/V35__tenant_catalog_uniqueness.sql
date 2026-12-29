ALTER TABLE equipment DROP CONSTRAINT IF EXISTS uk_equipment_code;
ALTER TABLE equipment DROP CONSTRAINT IF EXISTS equipment_code_key;
CREATE UNIQUE INDEX uk_equipment_enterprise_code ON equipment(enterprise_code, code);

ALTER TABLE device_category DROP CONSTRAINT IF EXISTS device_category_name_key;
CREATE UNIQUE INDEX uk_category_enterprise_name ON device_category(enterprise_code, name);
