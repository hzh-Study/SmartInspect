package com.smartinspect.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.Set;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/public/trial")
class TrialRegistrationController {
    private static final int TRIAL_DAYS=14,DEVICE_LIMIT=25,USER_LIMIT=10;
    private final Environment environment;private final EnterpriseRepository enterprises;private final AppUserRepository users;private final PasswordEncoder encoder;private final JdbcTemplate jdbc;
    TrialRegistrationController(Environment environment,EnterpriseRepository enterprises,AppUserRepository users,PasswordEncoder encoder,JdbcTemplate jdbc){this.environment=environment;this.enterprises=enterprises;this.users=users;this.encoder=encoder;this.jdbc=jdbc;}
    @GetMapping java.util.Map<String,Object> configuration(){return java.util.Map.of("available",!environment.getProperty("smartinspect.registration.verification-code","").isBlank(),"trialDays",TRIAL_DAYS,"deviceLimit",DEVICE_LIMIT,"userLimit",USER_LIMIT);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional
    RegistrationView register(@Valid @RequestBody TrialRequest input){
        String expected=environment.getProperty("smartinspect.registration.verification-code","");
        if(expected.isBlank())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"自助试用暂未开放，请联系平台管理员");
        if(!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),input.verificationCode().getBytes(StandardCharsets.UTF_8)))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"注册校验码不正确");
        String code=input.enterpriseCode().trim().toLowerCase(java.util.Locale.ROOT);
        if("default".equals(code)||enterprises.existsById(code))throw new ResponseStatusException(HttpStatus.CONFLICT,"企业标识已被使用");
        OffsetDateTime started=OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai")),ends=started.plusDays(TRIAL_DAYS);
        String oldSystem=jdbc.queryForObject("select current_setting('smartinspect.system',true)",String.class);
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code',?,true)",String.class,code);
        jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);
        try{
            enterprises.saveAndFlush(new Enterprise(code,input.enterpriseName().trim(),started,ends,input.contactEmail().trim().toLowerCase(java.util.Locale.ROOT)));
            users.saveAndFlush(new AppUser(code,input.adminEmployeeNo().trim(),input.adminName().trim(),encoder.encode(input.adminPassword()),Set.of(Role.ADMIN)));
            jdbc.queryForObject("select set_config('smartinspect.system',?,true)",String.class,oldSystem==null?"":oldSystem);
        }catch(org.springframework.dao.DataIntegrityViolationException duplicate){throw new ResponseStatusException(HttpStatus.CONFLICT,"企业标识或管理员工号已被使用");}
        return new RegistrationView(code,ends,TRIAL_DAYS,DEVICE_LIMIT,USER_LIMIT);
    }
    record TrialRequest(@NotBlank @Pattern(regexp="[a-z][a-z0-9-]{2,63}") String enterpriseCode,@NotBlank @Size(max=120) String enterpriseName,
        @NotBlank @Pattern(regexp="[A-Za-z0-9._-]{2,64}") String adminEmployeeNo,@NotBlank @Size(max=120) String adminName,
        @NotBlank @Email @Size(max=254) String contactEmail,@NotBlank @Size(min=12,max=128) String adminPassword,@NotBlank @Size(max=128) String verificationCode){}
    record RegistrationView(String enterpriseCode,OffsetDateTime trialEndsAt,int trialDays,int deviceLimit,int userLimit){}
}
