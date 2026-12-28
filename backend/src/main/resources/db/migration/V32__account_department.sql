ALTER TABLE app_user ADD COLUMN department_id BIGINT REFERENCES department(id);
