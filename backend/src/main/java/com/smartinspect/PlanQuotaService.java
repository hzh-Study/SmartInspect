package com.smartinspect;

import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class PlanQuotaService {
    private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    private final JdbcTemplate jdbc;
    public PlanQuotaService(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public Usage usage(String enterprise){return withSystem(()->{
        var limits=jdbc.queryForMap("SELECT trial_plan,trial_device_limit,trial_user_limit,ai_monthly_limit,trial_ends_at FROM enterprise WHERE code=?",enterprise);
        Long devices=jdbc.queryForObject("SELECT count(*) FROM equipment WHERE enterprise_code=?",Long.class,enterprise);
        Long users=jdbc.queryForObject("SELECT count(*) FROM app_user WHERE enterprise_code=? AND enabled=true",Long.class,enterprise);
        LocalDate first=LocalDate.now(ZONE).withDayOfMonth(1);
        Long ai=jdbc.queryForObject("SELECT COALESCE(sum(units),0) FROM ai_usage_event WHERE enterprise_code=? AND created_at>=?",Long.class,enterprise,first.atStartOfDay(ZONE).toOffsetDateTime());
        return new Usage((String)limits.get("trial_plan"),devices,(Integer)limits.get("trial_device_limit"),users,(Integer)limits.get("trial_user_limit"),ai,(Integer)limits.get("ai_monthly_limit"),(java.time.OffsetDateTime)limits.get("trial_ends_at"));
    });}
    public void requireDeviceCapacity(String enterprise){lockEnterprise(enterprise);Usage u=usage(enterprise);if(u.devices()>=u.deviceLimit())throw new ResponseStatusException(HttpStatus.CONFLICT,"已达到套餐设备数上限（"+u.deviceLimit()+" 台），请升级套餐");}
    public void requireUserCapacity(String enterprise){lockEnterprise(enterprise);Usage u=usage(enterprise);if(u.users()>=u.userLimit())throw new ResponseStatusException(HttpStatus.CONFLICT,"已达到套餐人员数上限（"+u.userLimit()+" 人），请升级套餐");}
    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void reserveAiCapacity(String enterprise,String employee,String feature,String requestId){
        jdbc.queryForObject("SELECT set_config('smartinspect.enterprise_code',?,true)",String.class,enterprise);
        lockAiQuota(enterprise);
        Boolean alreadyReserved=jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM ai_usage_event WHERE enterprise_code=? AND request_id=?)",Boolean.class,enterprise,requestId);
        if(Boolean.TRUE.equals(alreadyReserved))return;
        Usage current=usage(enterprise);
        if(current.aiUnits()+1>current.aiLimit())throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"本月 AI 用量已达套餐上限（"+current.aiLimit()+" 次）");
        jdbc.update("INSERT INTO ai_usage_event(employee_no,feature,request_id,units) VALUES (?,?,?,1) ON CONFLICT(enterprise_code,request_id) DO NOTHING",employee,feature,requestId);
    }
    public Usage updatePlan(String enterprise,String plan,int deviceLimit,int userLimit,int aiLimit){
        jdbc.queryForObject("SELECT set_config('smartinspect.enterprise_code',?,true)",String.class,enterprise);lockAiQuota(enterprise);
        jdbc.update("UPDATE enterprise SET trial_plan=?,trial_device_limit=?,trial_user_limit=?,ai_monthly_limit=?,trial_ends_at=CASE WHEN ?='TRIAL' THEN trial_ends_at ELSE NULL END WHERE code=?",plan,deviceLimit,userLimit,aiLimit,plan,enterprise);
        return usage(enterprise);
    }
    private void lockAiQuota(String enterprise){jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<Void>)connection->{try(var statement=connection.prepareStatement("SELECT pg_advisory_xact_lock(hashtextextended(?,0))")){statement.setString(1,enterprise+":ai-quota");try(var ignored=statement.executeQuery()){} }return null;});}
    private void lockEnterprise(String enterprise){withSystem(()->{jdbc.queryForObject("SELECT code FROM enterprise WHERE code=? FOR UPDATE",String.class,enterprise);return null;});}
    private <T>T withSystem(java.util.function.Supplier<T> action){String previous=jdbc.queryForObject("SELECT current_setting('smartinspect.system',true)",String.class);jdbc.queryForObject("SELECT set_config('smartinspect.system','true',true)",String.class);try{return action.get();}finally{jdbc.queryForObject("SELECT set_config('smartinspect.system',?,true)",String.class,previous==null?"":previous);}}
    public record Usage(String plan,long devices,int deviceLimit,long users,int userLimit,long aiUnits,int aiLimit,java.time.OffsetDateTime trialEndsAt){}
}
