package com.smartinspect.integrations;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class WebhookDeliveryService {
    private static final int[] RETRY_MINUTES={1,5,15,60};
    private final JdbcTemplate jdbc;
    private final WebhookSecretBox secrets;
    private final WebhookTransport transport;
    private final TransactionTemplate transactions;

    WebhookDeliveryService(JdbcTemplate jdbc,WebhookSecretBox secrets,WebhookTransport transport,PlatformTransactionManager manager){
        this.jdbc=jdbc;this.secrets=secrets;this.transport=transport;this.transactions=new TransactionTemplate(manager);
    }

    @Scheduled(fixedDelay=30000)
    public void dispatchDue(){
        List<Due> due=transactions.execute(status->claimDue());
        if(due==null)return;
        for(Due item:due)deliver(item);
    }

    private List<Due> claimDue(){
        jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);
        List<Due> candidates=jdbc.query("SELECT d.id,d.enterprise_code,d.payload::text,s.provider,s.delivery_url,s.secret_ciphertext,d.attempts FROM webhook_delivery d JOIN webhook_subscription s ON s.id=d.subscription_id WHERE d.status='PENDING' AND d.next_attempt_at<=CURRENT_TIMESTAMP AND (d.claim_expires_at IS NULL OR d.claim_expires_at<=CURRENT_TIMESTAMP) AND s.active ORDER BY d.id LIMIT 10 FOR UPDATE OF d SKIP LOCKED",
            (r,n)->new Due(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getInt(7),UUID.randomUUID()));
        for(Due item:candidates){
            jdbc.queryForObject("select set_config('smartinspect.enterprise_code',?,true)",String.class,item.enterpriseCode());
            jdbc.update("UPDATE webhook_delivery SET claim_token=?,claim_expires_at=CURRENT_TIMESTAMP+INTERVAL '1 minute' WHERE id=?",item.claimToken(),item.id());
        }
        return candidates;
    }

    private void deliver(Due item){
        int attempt=item.attempts()+1;Integer status=null;String error=null;boolean success=false;
        try{status=transport.send(item.provider(),URI.create(item.url()),secrets.decrypt(item.secretCiphertext()),item.payload(),System.currentTimeMillis()/1000);success=status>=200&&status<300;if(!success)error="HTTP "+status;}
        catch(Exception failure){error=failure.getClass().getSimpleName();}
        Integer responseStatus=status;boolean delivered=success;String failure=error;
        transactions.executeWithoutResult(tx->{
            jdbc.queryForObject("select set_config('smartinspect.enterprise_code',?,true)",String.class,item.enterpriseCode());
            if(delivered)jdbc.update("UPDATE webhook_delivery SET status='DELIVERED',attempts=?,last_http_status=?,last_error=NULL,last_attempt_at=CURRENT_TIMESTAMP,delivered_at=CURRENT_TIMESTAMP,claim_token=NULL,claim_expires_at=NULL WHERE id=? AND status='PENDING' AND claim_token=?",attempt,responseStatus,item.id(),item.claimToken());
            else if(attempt>=5)jdbc.update("UPDATE webhook_delivery SET status='FAILED',attempts=?,last_http_status=?,last_error=?,last_attempt_at=CURRENT_TIMESTAMP,claim_token=NULL,claim_expires_at=NULL WHERE id=? AND status='PENDING' AND claim_token=?",attempt,responseStatus,shortError(failure),item.id(),item.claimToken());
            else jdbc.update("UPDATE webhook_delivery SET attempts=?,last_http_status=?,last_error=?,last_attempt_at=CURRENT_TIMESTAMP,next_attempt_at=CURRENT_TIMESTAMP+(? * INTERVAL '1 minute'),claim_token=NULL,claim_expires_at=NULL WHERE id=? AND status='PENDING' AND claim_token=?",attempt,responseStatus,shortError(failure),RETRY_MINUTES[Math.min(attempt-1,RETRY_MINUTES.length-1)],item.id(),item.claimToken());
        });
    }

    private String shortError(String value){if(value==null)return "Delivery failed";return value.substring(0,Math.min(500,value.length()));}
    private record Due(long id,String enterpriseCode,String payload,String provider,String url,String secretCiphertext,int attempts,UUID claimToken){}
}
