DROP POLICY equipment_business_scope ON equipment;
CREATE POLICY equipment_business_scope ON equipment
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=equipment.enterprise_code AND u.employee_no=equipment.owner_employee_no
                AND business_scope_allows(equipment.enterprise_code, u.department_id, equipment.location_id))))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=equipment.enterprise_code AND u.employee_no=equipment.owner_employee_no
                AND business_scope_allows(equipment.enterprise_code, u.department_id, equipment.location_id))));

DROP POLICY tenant_isolation ON app_user_role;
CREATE POLICY tenant_isolation ON app_user_role
    USING (current_setting('smartinspect.system', true)='true' OR EXISTS (SELECT 1 FROM app_user u WHERE u.id=user_id))
    WITH CHECK (current_setting('smartinspect.system', true)='true' OR EXISTS (SELECT 1 FROM app_user u WHERE u.id=user_id));

DROP POLICY tenant_isolation ON app_user_custom_role;
CREATE POLICY tenant_isolation ON app_user_custom_role
    USING (current_setting('smartinspect.system', true)='true' OR EXISTS (SELECT 1 FROM app_user u WHERE u.id=user_id))
    WITH CHECK (current_setting('smartinspect.system', true)='true' OR EXISTS (SELECT 1 FROM app_user u WHERE u.id=user_id));

CREATE OR REPLACE FUNCTION equipment_scope_allows(tenant VARCHAR, equipment_id BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT current_setting('smartinspect.system', true)='true' OR EXISTS (
        SELECT 1 FROM equipment e
        JOIN app_user owner_user ON owner_user.enterprise_code=tenant AND owner_user.employee_no=e.owner_employee_no
        WHERE e.enterprise_code=tenant AND e.id=equipment_id
          AND business_scope_allows(tenant, owner_user.department_id, e.location_id)
    )
$$;

DROP POLICY inspection_plan_business_scope ON inspection_plan;
CREATE POLICY inspection_plan_business_scope ON inspection_plan
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM plan_equipment pe JOIN equipment e ON e.id=pe.equipment_id JOIN app_user u ON u.enterprise_code=e.enterprise_code AND u.employee_no=e.owner_employee_no
                WHERE pe.plan_id=inspection_plan.id AND business_scope_allows(inspection_plan.enterprise_code, u.department_id, e.location_id))))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM plan_equipment pe JOIN equipment e ON e.id=pe.equipment_id JOIN app_user u ON u.enterprise_code=e.enterprise_code AND u.employee_no=e.owner_employee_no
                WHERE pe.plan_id=inspection_plan.id AND business_scope_allows(inspection_plan.enterprise_code, u.department_id, e.location_id))));

DROP POLICY inspection_task_business_scope ON inspection_task;
CREATE POLICY inspection_task_business_scope ON inspection_task
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id));
DROP POLICY inspection_submission_business_scope ON inspection_submission;
CREATE POLICY inspection_submission_business_scope ON inspection_submission
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true' OR EXISTS (SELECT 1 FROM inspection_task t WHERE t.id=inspection_submission.task_id AND equipment_scope_allows(inspection_submission.enterprise_code, t.equipment_id))))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true' OR EXISTS (SELECT 1 FROM inspection_task t WHERE t.id=inspection_submission.task_id AND equipment_scope_allows(inspection_submission.enterprise_code, t.equipment_id))));
DROP POLICY repair_order_business_scope ON repair_order;
CREATE POLICY repair_order_business_scope ON repair_order
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default') AND equipment_scope_allows(enterprise_code, equipment_id));
