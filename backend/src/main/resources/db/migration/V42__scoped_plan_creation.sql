CREATE FUNCTION plan_create_scope_allows(tenant VARCHAR, assignee VARCHAR) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT current_setting('smartinspect.system', true)='true'
        OR EXISTS (
            SELECT 1
            FROM app_user actor
            JOIN app_user_custom_role ur ON ur.user_id=actor.id
            JOIN custom_role r ON r.id=ur.role_id AND r.enterprise_code=tenant
            JOIN custom_role_permission p ON p.role_id=r.id AND p.permission='INSPECTION_WRITE'
            JOIN custom_role_department rd ON rd.role_id=r.id
            JOIN custom_role_location rl ON rl.role_id=r.id
            JOIN app_user target ON target.enterprise_code=tenant AND target.employee_no=assignee
            WHERE actor.enterprise_code=tenant
              AND actor.employee_no=current_setting('smartinspect.employee_no', true)
              AND target.department_id IS NOT NULL
              AND department_contains(tenant, rd.department_id, target.department_id)
        )
$$;

DROP POLICY inspection_plan_business_scope ON inspection_plan;
CREATE POLICY inspection_plan_business_scope ON inspection_plan
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND EXISTS (SELECT 1 FROM plan_equipment pe JOIN equipment e ON e.id=pe.equipment_id JOIN app_user u ON u.enterprise_code=e.enterprise_code AND u.employee_no=e.owner_employee_no
            WHERE pe.plan_id=inspection_plan.id AND business_scope_allows(inspection_plan.enterprise_code, u.department_id, e.location_id)))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND plan_create_scope_allows(enterprise_code, assignee_employee_no));

DROP POLICY tenant_isolation ON plan_equipment;
CREATE POLICY plan_equipment_business_scope ON plan_equipment
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND equipment_scope_allows(enterprise_code, equipment_id))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND equipment_scope_allows(enterprise_code, equipment_id));
