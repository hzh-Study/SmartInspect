package com.smartinspect.integrations;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/org/webhooks") @Transactional
class WebhookController {
    private static final Set<String> PROVIDERS=Set.of("GENERIC","WECHAT_WORK","DINGTALK");
    private static final Set<String> EVENTS=Set.of("CREATED","ASSIGNED","ACCEPTED","COMPLETED","APPROVED","APPROVED_ON_BEHALF","REJECTED","CLOSED","RATED","SERVICE_TARGETS","*");
    private final JdbcTemplate jdbc;private final WebhookSecretBox secrets;
    WebhookController(JdbcTemplate jdbc,WebhookSecretBox secrets){this.jdbc=jdbc;this.secrets=secrets;}
    @GetMapping List<SubscriptionView> list(){return jdbc.query("SELECT id,label,provider,delivery_url,event_types,active,created_at FROM webhook_subscription ORDER BY id DESC",(r,n)->new SubscriptionView(r.getLong(1),r.getString(2),r.getString(3),masked(r.getString(4)),List.of((String[])r.getArray(5).getArray()),r.getBoolean(6),r.getObject(7,java.time.OffsetDateTime.class)));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) SubscriptionView create(@Valid @RequestBody CreateRequest input,Authentication actor){if(!PROVIDERS.contains(input.provider()))throw bad("适配器类型无效");if(!EVENTS.containsAll(input.eventTypes()))throw bad("事件类型无效");URI uri;try{uri=URI.create(input.url().trim());}catch(Exception e){throw bad("回调地址无效");}if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null)throw bad("回调地址必须使用 HTTPS 且不能包含用户信息");String encrypted;try{encrypted=secrets.encrypt(input.secret());}catch(IllegalStateException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,e.getMessage());}Long id=jdbc.queryForObject("INSERT INTO webhook_subscription(label,provider,delivery_url,secret_ciphertext,event_types,created_by) VALUES (?,?,?,?,string_to_array(? ,','),?) RETURNING id",Long.class,input.label().trim(),input.provider(),uri.toString(),encrypted,String.join(",",input.eventTypes()),actor.getName());return jdbc.queryForObject("SELECT id,label,provider,delivery_url,event_types,active,created_at FROM webhook_subscription WHERE id=?",(r,n)->new SubscriptionView(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),List.of((String[])r.getArray(5).getArray()),r.getBoolean(6),r.getObject(7,java.time.OffsetDateTime.class)),id);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void disable(@PathVariable long id){if(jdbc.update("UPDATE webhook_subscription SET active=false WHERE id=? AND active=true",id)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"回调不存在或已停用");}
    @GetMapping("/deliveries") List<DeliveryView> deliveries(){return jdbc.query("SELECT id,subscription_id,event_type,status,attempts,last_http_status,last_error,created_at,last_attempt_at,delivered_at,next_attempt_at FROM webhook_delivery ORDER BY id DESC LIMIT 200",(r,n)->new DeliveryView(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getInt(5),(Integer)r.getObject(6),r.getString(7),r.getObject(8,java.time.OffsetDateTime.class),r.getObject(9,java.time.OffsetDateTime.class),r.getObject(10,java.time.OffsetDateTime.class),r.getObject(11,java.time.OffsetDateTime.class)));}
    @PostMapping("/deliveries/{id}/retry") DeliveryView retry(@PathVariable long id){if(jdbc.update("UPDATE webhook_delivery SET status='PENDING',attempts=0,next_attempt_at=CURRENT_TIMESTAMP,last_error=NULL,last_http_status=NULL,claim_token=NULL,claim_expires_at=NULL WHERE id=? AND status='FAILED'",id)==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"只有最终失败的投递可重试");return jdbc.queryForObject("SELECT id,subscription_id,event_type,status,attempts,last_http_status,last_error,created_at,last_attempt_at,delivered_at,next_attempt_at FROM webhook_delivery WHERE id=?",(r,n)->new DeliveryView(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getInt(5),(Integer)r.getObject(6),r.getString(7),r.getObject(8,java.time.OffsetDateTime.class),r.getObject(9,java.time.OffsetDateTime.class),r.getObject(10,java.time.OffsetDateTime.class),r.getObject(11,java.time.OffsetDateTime.class)),id);}
    private String masked(String value){try{URI uri=URI.create(value);return uri.getScheme()+"://"+uri.getRawAuthority()+uri.getRawPath()+(uri.getRawQuery()==null?"":"?…");}catch(Exception e){return "HTTPS callback";}}
    private ResponseStatusException bad(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
    record CreateRequest(@NotBlank @Size(max=100) String label,@NotBlank String provider,@NotBlank @Size(max=2000) String url,@NotBlank @Size(max=500) String secret,@NotEmpty List<@NotBlank String> eventTypes){}
    record SubscriptionView(long id,String label,String provider,String url,List<String> eventTypes,boolean active,java.time.OffsetDateTime createdAt){}
    record DeliveryView(long id,long subscriptionId,String eventType,String status,int attempts,Integer lastHttpStatus,String lastError,java.time.OffsetDateTime createdAt,java.time.OffsetDateTime lastAttemptAt,java.time.OffsetDateTime deliveredAt,java.time.OffsetDateTime nextAttemptAt){}
}
