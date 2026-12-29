-- Existing single-enterprise records become part of the initial default enterprise.
-- Child records retain their existing foreign keys and are assigned the same owner.
DO $$
DECLARE
    table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'facility_location', 'device_category', 'equipment', 'inspection_item',
        'inspection_plan', 'plan_equipment', 'inspection_task', 'task_item_snapshot',
        'schedule_failure', 'inspection_submission', 'inspection_submission_item',
        'inspection_submission_photo', 'inspection_followup', 'repair_order',
        'repair_follower', 'repair_update', 'repair_event', 'repair_work',
        'repair_work_photo', 'staged_work_photo', 'account_audit'
    ] LOOP
        EXECUTE format('ALTER TABLE %I ADD COLUMN enterprise_code VARCHAR(64) NOT NULL DEFAULT %L REFERENCES enterprise(code)', table_name, 'default');
    END LOOP;
END $$;
