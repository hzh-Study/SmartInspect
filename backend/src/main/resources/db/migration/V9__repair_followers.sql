CREATE TABLE repair_follower (
 repair_id BIGINT NOT NULL REFERENCES repair_order(id) ON DELETE CASCADE,
 employee_no VARCHAR(64) NOT NULL,
 PRIMARY KEY (repair_id, employee_no)
);
