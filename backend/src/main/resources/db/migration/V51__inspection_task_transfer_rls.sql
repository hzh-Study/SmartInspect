ALTER TABLE inspection_task_transfer ENABLE ROW LEVEL SECURITY;
ALTER TABLE inspection_task_transfer FORCE ROW LEVEL SECURITY;
CREATE POLICY transfer_scope ON inspection_task_transfer
    USING (enterprise_code = COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
       AND EXISTS (SELECT 1 FROM inspection_task t WHERE t.id = task_id))
    WITH CHECK (enterprise_code = COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
       AND EXISTS (SELECT 1 FROM inspection_task t WHERE t.id = task_id));
