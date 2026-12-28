CREATE OR REPLACE FUNCTION equipment_scope_allows(tenant VARCHAR, equipment_id BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT current_setting('smartinspect.system', true)='true' OR EXISTS (
        SELECT 1 FROM equipment e JOIN app_user scope_user
          ON scope_user.enterprise_code=tenant
         AND scope_user.employee_no=CASE WHEN tenant='default' THEN current_setting('smartinspect.employee_no', true) ELSE e.owner_employee_no END
        WHERE e.enterprise_code=tenant AND e.id=equipment_id
          AND business_scope_allows(tenant, scope_user.department_id, e.location_id)
    )
$$;

DROP POLICY equipment_business_scope ON equipment;
CREATE POLICY equipment_business_scope ON equipment
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=equipment.enterprise_code AND u.employee_no=equipment.owner_employee_no
                AND business_scope_allows(equipment.enterprise_code, u.department_id, equipment.location_id))
            OR (equipment.enterprise_code='default' AND EXISTS (SELECT 1 FROM app_user u
                WHERE u.enterprise_code='default' AND u.employee_no=current_setting('smartinspect.employee_no', true)
                  AND business_scope_allows('default', u.department_id, equipment.location_id)))))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=equipment.enterprise_code AND u.employee_no=equipment.owner_employee_no
                AND business_scope_allows(equipment.enterprise_code, u.department_id, equipment.location_id))
            OR (equipment.enterprise_code='default' AND EXISTS (SELECT 1 FROM app_user u
                WHERE u.enterprise_code='default' AND u.employee_no=current_setting('smartinspect.employee_no', true)
                  AND business_scope_allows('default', u.department_id, equipment.location_id)))));
