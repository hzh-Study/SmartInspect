DROP POLICY knowledge_article_business_scope ON knowledge_article;
CREATE POLICY knowledge_article_business_scope ON knowledge_article
    USING (
        enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code',true),''),'default')
        AND (
            category_id IS NULL
            OR current_setting('smartinspect.system',true)='true'
            OR (enterprise_code='default' AND EXISTS (
                SELECT 1 FROM app_user u JOIN app_user_role ur ON ur.user_id=u.id
                WHERE u.enterprise_code=knowledge_article.enterprise_code
                  AND u.employee_no=current_setting('smartinspect.employee_no',true)
                  AND ur.role IN ('ADMIN','INSPECTOR','TECHNICIAN')
            ))
            OR EXISTS (
                SELECT 1
                FROM equipment e
                LEFT JOIN app_user owner_user ON owner_user.enterprise_code=e.enterprise_code AND owner_user.employee_no=e.owner_employee_no
                WHERE e.enterprise_code=knowledge_article.enterprise_code
                  AND e.category_id=knowledge_article.category_id
                  AND business_scope_allows(e.enterprise_code,owner_user.department_id,e.location_id)
            )
        )
    )
    WITH CHECK (
        enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code',true),''),'default')
        AND (category_id IS NULL OR current_setting('smartinspect.system',true)='true')
    );
