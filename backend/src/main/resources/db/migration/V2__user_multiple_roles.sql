CREATE TABLE app_user_role (
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    PRIMARY KEY (user_id, role)
);
INSERT INTO app_user_role(user_id, role) SELECT id, role FROM app_user;
ALTER TABLE app_user DROP COLUMN role;
