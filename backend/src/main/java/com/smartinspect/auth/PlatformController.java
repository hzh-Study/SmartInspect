package com.smartinspect.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Set;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;

@RestController
@RequestMapping("/api/platform")
class PlatformController {
    private final Environment env;
    private final EnterpriseRepository enterprises;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;
    private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    PlatformController(Environment env, EnterpriseRepository enterprises, AppUserRepository users, PasswordEncoder encoder, JdbcTemplate jdbc) {
        this.env = env; this.enterprises = enterprises; this.users = users; this.encoder = encoder; this.jdbc = jdbc;
    }

    @PostMapping("/login")
    java.util.Map<String, Boolean> login(@Valid @RequestBody PlatformLogin input, HttpServletRequest request, HttpServletResponse response) {
        String username = env.getProperty("smartinspect.platform.username", "");
        String password = env.getProperty("smartinspect.platform.password", "");
        if (username.isBlank() || password.isBlank() || !username.equals(input.username()) ||
                !MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8), input.password().getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "平台账号或密码错误");
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(username, null, List.of(new SimpleGrantedAuthority("ROLE_PLATFORM"))));
        SecurityContextHolder.setContext(context);
        request.getSession(true); request.changeSessionId(); contexts.saveContext(context, request, response);
        return java.util.Map.of("authenticated", true);
    }

    @PostMapping("/enterprises") @ResponseStatus(HttpStatus.CREATED) @Transactional
    java.util.Map<String, String> create(@Valid @RequestBody CreateEnterprise input) {
        String previousEnterprise = jdbc.queryForObject("select current_setting('smartinspect.enterprise_code', true)", String.class);
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, input.code());
        if (enterprises.existsById(input.code()) || users.existsByEnterpriseCodeAndEmployeeNo(input.code(), input.adminEmployeeNo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "企业标识或工号已存在");
        }
        enterprises.save(new Enterprise(input.code(), input.name()));
        users.save(new AppUser(input.code(), input.adminEmployeeNo(), input.adminName(), encoder.encode(input.adminPassword()), Set.of(Role.ADMIN)));
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class,
                previousEnterprise == null ? "" : previousEnterprise);
        return java.util.Map.of("code", input.code());
    }

    @GetMapping("/enterprises")
    List<PlatformEnterpriseView> enterprises(){return this.enterprises.findAll().stream().map(e->new PlatformEnterpriseView(e.getCode(),e.getName(),e.isEnabled(),e.getTrialPlan(),e.getTrialStartedAt(),e.getTrialEndsAt(),e.getTrialDeviceLimit(),e.getTrialUserLimit())).toList();}
    @PostMapping("/enterprises/{code}/disable") @Transactional
    PlatformEnterpriseView disable(@PathVariable String code){if("default".equals(code))throw new ResponseStatusException(HttpStatus.CONFLICT,"默认企业不能停用");Enterprise enterprise=this.enterprises.findById(code).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"企业不存在"));enterprise.disable();this.enterprises.flush();return PlatformEnterpriseView.from(enterprise);}
    @PostMapping("/enterprises/{code}/enable") @Transactional
    PlatformEnterpriseView enable(@PathVariable String code){Enterprise enterprise=this.enterprises.findById(code).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"企业不存在"));enterprise.enable();this.enterprises.flush();return PlatformEnterpriseView.from(enterprise);}
    record PlatformEnterpriseView(String code,String name,boolean enabled,String plan,java.time.OffsetDateTime trialStartedAt,java.time.OffsetDateTime trialEndsAt,int deviceLimit,int userLimit){static PlatformEnterpriseView from(Enterprise e){return new PlatformEnterpriseView(e.getCode(),e.getName(),e.isEnabled(),e.getTrialPlan(),e.getTrialStartedAt(),e.getTrialEndsAt(),e.getTrialDeviceLimit(),e.getTrialUserLimit());}}

    record PlatformLogin(@NotBlank String username, @NotBlank String password) {}
    record CreateEnterprise(@NotBlank @Size(max=64) String code, @NotBlank @Size(max=120) String name,
            @NotBlank @Size(max=64) String adminEmployeeNo, @NotBlank @Size(max=120) String adminName,
            @NotBlank @Size(min=12, max=128) String adminPassword) {}
}
