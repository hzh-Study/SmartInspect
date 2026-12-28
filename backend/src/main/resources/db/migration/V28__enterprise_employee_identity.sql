ALTER TABLE app_user DROP CONSTRAINT app_user_employee_no_key;
ALTER TABLE app_user ADD CONSTRAINT uk_app_user_enterprise_employee UNIQUE (enterprise_code, employee_no);
