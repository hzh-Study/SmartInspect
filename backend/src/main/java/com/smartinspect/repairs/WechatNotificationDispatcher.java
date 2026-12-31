package com.smartinspect.repairs;

import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class WechatNotificationDispatcher {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final WechatSubscriptionClient client;
    private final Environment environment;
    WechatNotificationDispatcher(JdbcTemplate jdbc,org.springframework.transaction.PlatformTransactionManager manager,WechatSubscriptionClient client,Environment environment){this.jdbc=jdbc;this.transactions=new TransactionTemplate(manager);this.client=client;this.environment=environment;}

    @Scheduled(fixedDelay=30000)
    void dispatchDue(){
        if(!client.configured())return;
        List<String> tenants=jdbc.query("SELECT code FROM enterprise WHERE enabled=true ORDER BY code",(r,n)->r.getString(1));
        for(String tenant:tenants)for(Pending pending:claim(tenant)){
            if(template(pending.eventType()).isBlank())continue;
            try{client.sendSubscription(pending.openid(),template(pending.eventType()),pending.ticket(),pending.message());finish(pending,true,null);}
            catch(RuntimeException failure){finish(pending,false,failure.getMessage());}
        }
    }

    private List<Pending> claim(String tenant){return transactions.execute(status->{
        context(tenant);
        List<Candidate> candidates=jdbc.query("""
        SELECT n.id,n.employee_no,n.event_type,n.ticket_no,n.message,u.wechat_openid
        FROM notification_outbox n
        JOIN message_subscription s ON s.enterprise_code=n.enterprise_code AND s.employee_no=n.employee_no AND s.event_type=n.event_type AND s.consented=true
        JOIN app_user u ON u.enterprise_code=n.enterprise_code AND u.employee_no=n.employee_no AND u.enabled=true
        WHERE n.enterprise_code=? AND n.delivery_state='PENDING' AND n.next_attempt_at<=CURRENT_TIMESTAMP
          AND (n.claim_until IS NULL OR n.claim_until<CURRENT_TIMESTAMP) AND u.wechat_openid IS NOT NULL
          AND NOT EXISTS (SELECT 1 FROM notification_outbox older WHERE older.enterprise_code=n.enterprise_code AND older.employee_no=n.employee_no AND older.event_type=n.event_type AND older.delivery_state='PENDING' AND older.id<n.id)
        ORDER BY n.id LIMIT 50 FOR UPDATE OF n SKIP LOCKED
        """,(r,n)->new Candidate(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6)),tenant);
        List<Pending> claimed=new ArrayList<>();for(Candidate candidate:candidates){if(template(candidate.eventType()).isBlank())continue;String token=UUID.randomUUID().toString();int updated=jdbc.update("UPDATE notification_outbox SET claim_token=?::uuid,claim_until=CURRENT_TIMESTAMP+INTERVAL '2 minutes',attempts=attempts+1,last_attempt_at=CURRENT_TIMESTAMP WHERE id=? AND enterprise_code=?",token,candidate.id(),tenant);if(updated==1)claimed.add(new Pending(tenant,candidate.id(),candidate.employee(),candidate.eventType(),candidate.ticket(),candidate.message(),candidate.openid(),token));}return claimed;});}

    private void finish(Pending pending,boolean sent,String error){transactions.executeWithoutResult(status->{context(pending.tenant());if(sent){jdbc.update("UPDATE notification_outbox SET delivery_state='SENT',delivered_at=CURRENT_TIMESTAMP,last_error=NULL,claim_token=NULL,claim_until=NULL WHERE id=? AND enterprise_code=? AND claim_token=?::uuid",pending.id(),pending.tenant(),pending.claimToken());jdbc.update("UPDATE message_subscription SET consented=false,updated_at=CURRENT_TIMESTAMP WHERE enterprise_code=? AND employee_no=? AND event_type=? AND consented=true",pending.tenant(),pending.employee(),pending.eventType());}else{String safe=error==null?"微信订阅消息发送失败":error.substring(0,Math.min(error.length(),500));jdbc.update("UPDATE notification_outbox SET delivery_state=CASE WHEN attempts>=5 THEN 'FAILED' ELSE 'PENDING' END,next_attempt_at=CURRENT_TIMESTAMP+make_interval(secs=>LEAST(3600,30*(1<<LEAST(attempts,6)))),last_error=?,claim_token=NULL,claim_until=NULL WHERE id=? AND enterprise_code=? AND claim_token=?::uuid",safe,pending.id(),pending.tenant(),pending.claimToken());}});}
    private String template(String event){return switch(event){case "REPAIR_ASSIGNED"->environment.getProperty("smartinspect.wechat.templates.repair-assigned","");case "REPAIR_UPDATED"->environment.getProperty("smartinspect.wechat.templates.repair-updated","");case "REPAIR_OVERDUE"->environment.getProperty("smartinspect.wechat.templates.repair-overdue","");case "REPAIR_ACCEPTANCE"->environment.getProperty("smartinspect.wechat.templates.repair-acceptance","");default->"";};}
    private void context(String tenant){jdbc.queryForObject("SELECT set_config('smartinspect.enterprise_code',?,true)",String.class,tenant);jdbc.queryForObject("SELECT set_config('smartinspect.employee_no','system',true)",String.class);jdbc.queryForObject("SELECT set_config('smartinspect.system','true',true)",String.class);}
    private record Candidate(long id,String employee,String eventType,String ticket,String message,String openid){}
    private record Pending(String tenant,long id,String employee,String eventType,String ticket,String message,String openid,String claimToken){}
}
