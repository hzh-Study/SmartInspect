package com.smartinspect.repairs;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class RepairDeadlineNotifier {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    RepairDeadlineNotifier(JdbcTemplate jdbc,org.springframework.transaction.PlatformTransactionManager manager){this.jdbc=jdbc;this.transactions=new TransactionTemplate(manager);}

    @Scheduled(fixedDelay=300000)
    void enqueueDue(){
        List<String> tenants=jdbc.query("SELECT code FROM enterprise WHERE enabled=true ORDER BY code",(r,n)->r.getString(1));
        for(String tenant:tenants)transactions.executeWithoutResult(status->{context(tenant);jdbc.update("""
            INSERT INTO notification_outbox(enterprise_code,employee_no,event_type,ticket_no,message,event_key)
            SELECT r.enterprise_code,recipient.employee_no,'REPAIR_OVERDUE',r.ticket_no,
                   CASE deadline.kind WHEN 'RESPONSE' THEN '维修工单响应已超时：' ELSE '维修工单完成已超时：' END||r.ticket_no,
                   'repair:'||r.id||':'||recipient.employee_no||':'||deadline.kind
            FROM repair_order r
            CROSS JOIN LATERAL (
                SELECT r.reporter_employee_no AS employee_no
                UNION SELECT r.technician_employee_no WHERE r.technician_employee_no IS NOT NULL
                UNION SELECT u.employee_no FROM app_user u JOIN app_user_role ur ON ur.user_id=u.id WHERE u.enterprise_code=r.enterprise_code AND u.enabled=true AND ur.role='ADMIN'
            ) recipient
            CROSS JOIN LATERAL (
                SELECT 'RESPONSE' AS kind WHERE r.status IN ('NEW','ASSIGNED') AND r.response_due_at<CURRENT_TIMESTAMP
                UNION ALL
                SELECT 'COMPLETION' AS kind WHERE r.status IN ('NEW','ASSIGNED','IN_PROGRESS','PENDING_ACCEPTANCE') AND r.completion_due_at<CURRENT_TIMESTAMP
            ) deadline
            WHERE r.enterprise_code=? AND recipient.employee_no IS NOT NULL
            ON CONFLICT (event_key) WHERE event_key IS NOT NULL DO NOTHING
            """,tenant);});
    }
    private void context(String tenant){jdbc.queryForObject("SELECT set_config('smartinspect.enterprise_code',?,true)",String.class,tenant);jdbc.queryForObject("SELECT set_config('smartinspect.employee_no','system',true)",String.class);jdbc.queryForObject("SELECT set_config('smartinspect.system','true',true)",String.class);}
}
