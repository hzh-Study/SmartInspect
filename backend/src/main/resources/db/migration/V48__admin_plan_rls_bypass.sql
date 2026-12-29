DROP POLICY inspection_plan_business_scope ON inspection_plan;
CREATE POLICY inspection_plan_business_scope ON inspection_plan
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM plan_equipment pe JOIN equipment e ON e.id=pe.equipment_id JOIN app_user u ON u.enterprise_code=e.enterprise_code AND u.employee_no=e.owner_employee_no
                WHERE pe.plan_id=inspection_plan.id AND business_scope_allows(inspection_plan.enterprise_code, u.department_id, e.location_id))
            OR (current_setting('smartinspect.plan_create', true)='true'
                AND plan_create_scope_allows(enterprise_code, assignee_employee_no))))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND plan_create_scope_allows(enterprise_code, assignee_employee_no));
