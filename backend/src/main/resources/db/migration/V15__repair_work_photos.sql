CREATE TABLE repair_work_photo (
 work_id BIGINT NOT NULL REFERENCES repair_work(id) ON DELETE CASCADE,
 object_key VARCHAR(500) NOT NULL,
 PRIMARY KEY (work_id, object_key)
);
