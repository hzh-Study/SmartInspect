ALTER TABLE inspection_task_transfer DROP CONSTRAINT inspection_task_transfer_task_id_fkey;
ALTER TABLE inspection_task_transfer ADD CONSTRAINT inspection_task_transfer_task_id_fkey
    FOREIGN KEY (task_id) REFERENCES inspection_task(id) ON DELETE CASCADE;
