DROP POLICY facility_location_scope ON facility_location;
CREATE POLICY facility_location_scope ON facility_location
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=facility_location.enterprise_code
                AND u.employee_no=current_setting('smartinspect.employee_no', true)
                AND business_scope_allows(facility_location.enterprise_code, u.department_id, facility_location.id))
            OR (current_setting('smartinspect.location_create', true)='true' AND parent_id IS NOT NULL
                AND EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=facility_location.enterprise_code
                    AND u.employee_no=current_setting('smartinspect.employee_no', true)
                    AND business_scope_allows(facility_location.enterprise_code, u.department_id, facility_location.parent_id)))))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code', true), ''), 'default')
        AND (current_setting('smartinspect.system', true)='true'
            OR (parent_id IS NOT NULL AND EXISTS (SELECT 1 FROM app_user u WHERE u.enterprise_code=facility_location.enterprise_code
                AND u.employee_no=current_setting('smartinspect.employee_no', true)
                AND business_scope_allows(facility_location.enterprise_code, u.department_id, facility_location.parent_id)))));
