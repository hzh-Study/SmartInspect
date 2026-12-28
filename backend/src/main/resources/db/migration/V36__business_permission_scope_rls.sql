CREATE FUNCTION department_contains(tenant VARCHAR, granted BIGINT, target BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    WITH RECURSIVE descendants(id) AS (
        SELECT id FROM department WHERE enterprise_code=tenant AND id=granted
        UNION ALL
        SELECT d.id FROM department d JOIN descendants p ON d.parent_id=p.id WHERE d.enterprise_code=tenant
    ) SELECT EXISTS (SELECT 1 FROM descendants WHERE id=target)
$$;

CREATE FUNCTION location_contains(tenant VARCHAR, granted BIGINT, target BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    WITH RECURSIVE descendants(id) AS (
        SELECT id FROM facility_location WHERE enterprise_code=tenant AND id=granted
        UNION ALL
        SELECT l.id FROM facility_location l JOIN descendants p ON l.parent_id=p.id WHERE l.enterprise_code=tenant
    ) SELECT EXISTS (SELECT 1 FROM descendants WHERE id=target)
$$;

CREATE FUNCTION business_scope_allows(tenant VARCHAR, target_department BIGINT, target_location BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT
        current_setting('smartinspect.system', true) = 'true'
        OR EXISTS (
            SELECT 1 FROM app_user u JOIN app_user_role ur ON ur.user_id=u.id
            WHERE u.enterprise_code=tenant AND u.employee_no=current_setting('smartinspect.employee_no', true) AND ur.role='ADMIN'
        )
        OR (tenant='default' AND EXISTS (
            SELECT 1 FROM app_user u WHERE u.enterprise_code=tenant AND u.employee_no=current_setting('smartinspect.employee_no', true)
        ))
        OR (
            target_department IS NOT NULL AND target_location IS NOT NULL
            AND EXISTS (
                SELECT 1
                FROM app_user u
                JOIN app_user_custom_role ur ON ur.user_id=u.id
                JOIN custom_role r ON r.id=ur.role_id AND r.enterprise_code=tenant
                JOIN custom_role_permission p ON p.role_id=r.id
                JOIN custom_role_department rd ON rd.role_id=r.id
                JOIN custom_role_location rl ON rl.role_id=r.id
                WHERE u.enterprise_code=tenant
                  AND u.employee_no=current_setting('smartinspect.employee_no', true)
                  AND p.permission=current_setting('smartinspect.permission', true)
                  AND department_contains(tenant, rd.department_id, target_department)
                  AND location_contains(tenant, rl.location_id, target_location)
            )
        )
$$;

CREATE FUNCTION equipment_scope_allows(tenant VARCHAR, equipment_id BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT EXISTS (
        SELECT 1 FROM equipment e
        JOIN app_user owner_user ON owner_user.enterprise_code=tenant AND owner_user.employee_no=e.owner_employee_no
        WHERE e.enterprise_code=tenant AND e.id=equipment_id
          AND business_scope_allows(tenant, owner_user.department_id, e.location_id)
    )
$$;

DO $$
DECLARE table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY['equipment', 'inspection_plan', 'inspection_task', 'inspection_submission', 'repair_order'] LOOP
        EXECUTE format('DROP POLICY tenant_isolation ON %I', table_name);
    END LOOP;

    CREATE POLICY equipment_business_scope ON equipment
        USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
            AND EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=equipment.enterprise_code AND u.employee_no=equipment.owner_employee_no
                AND business_scope_allows(equipment.enterprise_code, u.department_id, equipment.location_id)))
        WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
            AND EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=equipment.enterprise_code AND u.employee_no=equipment.owner_employee_no
                AND business_scope_allows(equipment.enterprise_code, u.department_id, equipment.location_id)));

    CREATE POLICY inspection_plan_business_scope ON inspection_plan
        USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
            AND EXISTS (SELECT 1 FROM plan_equipment pe JOIN equipment e ON e.id=pe.equipment_id JOIN app_user u ON u.enterprise_code=e.enterprise_code AND u.employee_no=e.owner_employee_no
                WHERE pe.plan_id=inspection_plan.id AND business_scope_allows(inspection_plan.enterprise_code, u.department_id, e.location_id)))
        WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
            AND EXISTS (SELECT 1 FROM plan_equipment pe JOIN equipment e ON e.id=pe.equipment_id JOIN app_user u ON u.enterprise_code=e.enterprise_code AND u.employee_no=e.owner_employee_no
                WHERE pe.plan_id=inspection_plan.id AND business_scope_allows(inspection_plan.enterprise_code, u.department_id, e.location_id)));

    CREATE POLICY inspection_task_business_scope ON inspection_task
        USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id))
        WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id));
    CREATE POLICY inspection_submission_business_scope ON inspection_submission
        USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
            AND EXISTS (SELECT 1 FROM inspection_task t WHERE t.id=inspection_submission.task_id AND equipment_scope_allows(inspection_submission.enterprise_code, t.equipment_id)))
        WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
            AND EXISTS (SELECT 1 FROM inspection_task t WHERE t.id=inspection_submission.task_id AND equipment_scope_allows(inspection_submission.enterprise_code, t.equipment_id)));
    CREATE POLICY repair_order_business_scope ON repair_order
        USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id))
        WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id));
END $$;
