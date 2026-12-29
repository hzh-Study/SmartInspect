CREATE TABLE enterprise (
    code VARCHAR(64) PRIMARY KEY,
    name VARCHAR(120) NOT NULL
);
INSERT INTO enterprise(code, name) VALUES ('default', '默认企业');
ALTER TABLE app_user ADD CONSTRAINT fk_app_user_enterprise FOREIGN KEY (enterprise_code) REFERENCES enterprise(code);
