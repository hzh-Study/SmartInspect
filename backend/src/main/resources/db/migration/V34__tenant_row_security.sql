-- Every request carries a transaction-local enterprise identity. Keep the
-- default enterprise as the compatibility context for old tests and jobs.
CREATE FUNCTION set_enterprise_context() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.enterprise_code := COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default');
    RETURN NEW;
END;
$$;

DO $$
DECLARE
    table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'app_user', 'department', 'custom_role',
        'facility_location', 'device_category', 'equipment', 'inspection_item',
        'inspection_plan', 'plan_equipment', 'inspection_task', 'task_item_snapshot',
        'schedule_failure', 'inspection_submission', 'inspection_submission_item',
        'inspection_submission_photo', 'inspection_followup', 'repair_order',
        'repair_follower', 'repair_update', 'repair_event', 'repair_work',
        'repair_work_photo', 'staged_work_photo', 'account_audit'
    ] LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', table_name);
        EXECUTE format('CREATE POLICY tenant_isolation ON %I USING (enterprise_code = COALESCE(NULLIF(current_setting(''smartinspect.enterprise_code'', true), ''''), ''default'')) WITH CHECK (enterprise_code = COALESCE(NULLIF(current_setting(''smartinspect.enterprise_code'', true), ''''), ''default''))', table_name);
    END LOOP;

    FOREACH table_name IN ARRAY ARRAY['app_user_role', 'app_user_custom_role'] LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', table_name);
        EXECUTE format('CREATE POLICY tenant_isolation ON %I USING (EXISTS (SELECT 1 FROM app_user u WHERE u.id=user_id)) WITH CHECK (EXISTS (SELECT 1 FROM app_user u WHERE u.id=user_id))', table_name);
    END LOOP;

    FOREACH table_name IN ARRAY ARRAY['custom_role_permission', 'custom_role_department', 'custom_role_location'] LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', table_name);
        EXECUTE format('CREATE POLICY tenant_isolation ON %I USING (EXISTS (SELECT 1 FROM custom_role r WHERE r.id=role_id)) WITH CHECK (EXISTS (SELECT 1 FROM custom_role r WHERE r.id=role_id))', table_name);
    END LOOP;

    FOREACH table_name IN ARRAY ARRAY[
        'app_user', 'department', 'custom_role',
        'facility_location', 'device_category', 'equipment', 'inspection_item',
        'inspection_plan', 'plan_equipment', 'inspection_task', 'task_item_snapshot',
        'schedule_failure', 'inspection_submission', 'inspection_submission_item',
        'inspection_submission_photo', 'inspection_followup', 'repair_order',
        'repair_follower', 'repair_update', 'repair_event', 'repair_work',
        'repair_work_photo', 'staged_work_photo', 'account_audit'
    ] LOOP
        EXECUTE format('CREATE TRIGGER tenant_insert_context BEFORE INSERT ON %I FOR EACH ROW EXECUTE FUNCTION set_enterprise_context()', table_name);
    END LOOP;
END $$;
