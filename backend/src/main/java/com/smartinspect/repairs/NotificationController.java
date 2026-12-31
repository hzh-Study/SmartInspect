package com.smartinspect.repairs;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@Transactional
class NotificationController {
    private static final List<String> EVENTS=List.of("REPAIR_ASSIGNED","REPAIR_UPDATED","REPAIR_OVERDUE","REPAIR_ACCEPTANCE");
    private final JdbcTemplate jdbc;
    private final org.springframework.core.env.Environment environment;
    private final WechatSubscriptionClient wechat;
    NotificationController(JdbcTemplate jdbc,org.springframework.core.env.Environment environment,WechatSubscriptionClient wechat){this.jdbc=jdbc;this.environment=environment;this.wechat=wechat;}

    @GetMapping("/api/notifications") List<NotificationView> notifications(Authentication actor){
        return jdbc.query("SELECT id,event_type,ticket_no,message,created_at,read_at FROM notification_outbox WHERE employee_no=? ORDER BY created_at DESC,id DESC LIMIT 100",
            (rs,row)->new NotificationView(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getObject(5,OffsetDateTime.class),rs.getObject(6,OffsetDateTime.class)),actor.getName());
    }
    @PostMapping("/api/notifications/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable long id,Authentication actor){int updated=jdbc.update("UPDATE notification_outbox SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP) WHERE id=? AND employee_no=?",id,actor.getName());if(updated==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"通知不存在");}
    @GetMapping("/api/notifications/preferences") List<PreferenceView> preferences(Authentication actor){
        var saved=jdbc.query("SELECT event_type,consented,updated_at FROM message_subscription WHERE employee_no=?",(rs,row)->new PreferenceView(rs.getString(1),rs.getBoolean(2),rs.getObject(3,OffsetDateTime.class)),actor.getName());
        java.util.Map<String,PreferenceView> byEvent=new java.util.HashMap<>();saved.forEach(p->byEvent.put(p.eventType(),p));
        return EVENTS.stream().map(e->byEvent.getOrDefault(e,new PreferenceView(e,false,null))).toList();
    }
    @PutMapping("/api/notifications/preferences") PreferenceView preference(@RequestBody PreferenceInput input,Authentication actor){
        if(!EVENTS.contains(input.eventType()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"订阅类型无效");
        jdbc.update("INSERT INTO message_subscription(employee_no,event_type,consented,updated_at) VALUES (?,?,?,CURRENT_TIMESTAMP) ON CONFLICT(enterprise_code,employee_no,event_type) DO UPDATE SET consented=EXCLUDED.consented,updated_at=CURRENT_TIMESTAMP",actor.getName(),input.eventType(),input.consented());
        return jdbc.queryForObject("SELECT event_type,consented,updated_at FROM message_subscription WHERE employee_no=? AND event_type=?",(rs,row)->new PreferenceView(rs.getString(1),rs.getBoolean(2),rs.getObject(3,OffsetDateTime.class)),actor.getName(),input.eventType());
    }
    @GetMapping("/api/notifications/templates") java.util.Map<String,String> templates(){return java.util.Map.of(
        "REPAIR_ASSIGNED",environment.getProperty("smartinspect.wechat.templates.repair-assigned",""),
        "REPAIR_UPDATED",environment.getProperty("smartinspect.wechat.templates.repair-updated",""),
        "REPAIR_OVERDUE",environment.getProperty("smartinspect.wechat.templates.repair-overdue",""),
        "REPAIR_ACCEPTANCE",environment.getProperty("smartinspect.wechat.templates.repair-acceptance",""));}
    @PostMapping("/api/notifications/wechat/identity") @ResponseStatus(HttpStatus.NO_CONTENT)
    void bindWechatIdentity(@Valid @RequestBody WechatIdentityInput input,Authentication actor){String openid=wechat.exchangeOpenId(input.code());try{int changed=jdbc.update("UPDATE app_user SET wechat_openid=? WHERE enterprise_code=? AND employee_no=? AND enabled=true",openid,(String)actor.getDetails(),actor.getName());if(changed==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"账号不存在或已停用");}catch(org.springframework.dao.DataIntegrityViolationException conflict){throw new ResponseStatusException(HttpStatus.CONFLICT,"该微信小程序身份已绑定其他账号",conflict);}}
    record NotificationView(long id,String eventType,String ticketNo,String message,OffsetDateTime createdAt,OffsetDateTime readAt){}
    record PreferenceView(String eventType,boolean consented,OffsetDateTime updatedAt){}
    record PreferenceInput(String eventType,boolean consented){}
    record WechatIdentityInput(@NotBlank @Size(max=256) String code){}
}
