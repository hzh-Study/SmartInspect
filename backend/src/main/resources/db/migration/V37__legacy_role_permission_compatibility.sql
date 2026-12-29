CREATE OR REPLACE FUNCTION business_scope_allows(tenant VARCHAR, target_department BIGINT, target_location BIGINT) RETURNS BOOLEAN
LANGUAGE SQL STABLE AS $$
    SELECT
        current_setting('smartinspect.system', true) = 'true'
        OR EXISTS (
            SELECT 1 FROM app_user u JOIN app_user_role ur ON ur.user_id=u.id
            WHERE u.enterprise_code=tenant AND u.employee_no=current_setting('smartinspect.employee_no', true) AND ur.role='ADMIN'
        )
        OR (tenant='default' AND EXISTS (
            SELECT 1 FROM app_user u JOIN app_user_role ur ON ur.user_id=u.id
            WHERE u.enterprise_code=tenant AND u.employee_no=current_setting('smartinspect.employee_no', true)
              AND CASE current_setting('smartinspect.permission', true)
                WHEN 'EQUIPMENT_READ' THEN ur.role IN ('ADMIN','INSPECTOR','TECHNICIAN')
                WHEN 'EQUIPMENT_WRITE' THEN ur.role='ADMIN'
                WHEN 'INSPECTION_READ' THEN ur.role IN ('ADMIN','INSPECTOR')
                WHEN 'INSPECTION_WRITE' THEN ur.role IN ('ADMIN','INSPECTOR')
                WHEN 'REPAIR_READ' THEN ur.role IN ('ADMIN','EMPLOYEE','TECHNICIAN')
                WHEN 'REPAIR_WRITE' THEN ur.role IN ('ADMIN','EMPLOYEE','TECHNICIAN')
                WHEN 'REPORT_READ' THEN ur.role='ADMIN'
                WHEN 'ACCOUNT_MANAGE' THEN ur.role='ADMIN'
                ELSE FALSE
              END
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
