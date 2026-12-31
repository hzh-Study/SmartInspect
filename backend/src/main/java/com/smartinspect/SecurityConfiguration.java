package com.smartinspect;

import com.smartinspect.auth.AppUserRepository;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AppUserRepository users, JdbcTemplate jdbc,
            PlatformTransactionManager transactionManager, RequestTransactionBoundary requestTransactions) throws Exception {
        return http
            .csrf(org.springframework.security.config.Customizer.withDefaults())
            .securityContext(context -> context.securityContextRepository(new HttpSessionSecurityContextRepository()))
            .addFilterBefore(new org.springframework.web.filter.OncePerRequestFilter(){
                @Override protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response,jakarta.servlet.FilterChain chain) throws java.io.IOException,jakarta.servlet.ServletException {
                    var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                    boolean apiCredential=false;java.util.Set<String> apiScopes=java.util.Set.of();
                    if ((auth==null||!auth.isAuthenticated()||auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) && request.getRequestURI().startsWith("/api/open/")) {
                        String header=request.getHeader("Authorization");if(header==null||!header.startsWith("Bearer ")){response.sendError(401);return;}
                        String secret=header.substring(7).trim();if(secret.length()>200){response.sendError(401);return;}
                        String digest;try{digest=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
                        var template=new org.springframework.transaction.support.TransactionTemplate(transactionManager);
                        ApiCredentialIdentity identity=template.execute(status->{jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);var found=jdbc.query("SELECT enterprise_code,created_by,scopes,id FROM enterprise_api_credential WHERE secret_sha256=? AND revoked_at IS NULL",r->r.next()?new ApiCredentialIdentity(r.getString(1),r.getString(2),java.util.List.of((String[])r.getArray(3).getArray()),r.getLong(4)):null,digest);if(found!=null){jdbc.queryForObject("select set_config('smartinspect.enterprise_code',?,true)",String.class,found.enterprise());jdbc.update("UPDATE enterprise_api_credential SET last_used_at=CURRENT_TIMESTAMP WHERE id=?",found.id());}return found;});
                        if(identity==null){response.sendError(401);return;}
                        var token=org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(identity.employee(),null,java.util.List.of());token.setDetails(identity.enterprise());
                        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(token);auth=token;apiCredential=true;apiScopes=java.util.Set.copyOf(identity.scopes());
                    }
                    if (auth == null || !auth.isAuthenticated() || auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
                        chain.doFilter(request,response); return;
                    }
                    if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_PLATFORM"))) {
                            if (!request.getRequestURI().startsWith("/api/platform/") && !request.getRequestURI().equals("/api/auth/logout")) { response.sendError(403); return; }
                            chain.doFilter(request,response); return;
                    }
                    if (!(auth.getDetails() instanceof String enterpriseCode)) {
                        org.springframework.security.core.context.SecurityContextHolder.clearContext(); response.sendError(401); return;
                    }
                    boolean ownsTransaction = !org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive();
                    TransactionStatus transaction = ownsTransaction
                            ? transactionManager.getTransaction(new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRED)) : null;
                    String previousEnterprise = null;
                    String previousEmployee = null;
                    String previousPermission = null;
                    String previousSystem = null;
                    try {
                        previousEnterprise = jdbc.queryForObject("select current_setting('smartinspect.enterprise_code', true)", String.class);
                        previousEmployee = jdbc.queryForObject("select current_setting('smartinspect.employee_no', true)", String.class);
                        previousPermission = jdbc.queryForObject("select current_setting('smartinspect.permission', true)", String.class);
                        previousSystem = jdbc.queryForObject("select current_setting('smartinspect.system', true)", String.class);
                        jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, enterpriseCode);
                        jdbc.queryForObject("select set_config('smartinspect.employee_no', ?, true)", String.class, auth.getName());
                        String permission = businessPermission(request.getMethod(), request.getRequestURI());
                        if (isBusinessRoute(request.getRequestURI()) && permission == null) {
                            restoreContext(jdbc, previousEnterprise, previousEmployee, previousPermission, previousSystem);
                            if (ownsTransaction) transactionManager.rollback(transaction);
                            response.sendError(403); return;
                        }
                        jdbc.queryForObject("select set_config('smartinspect.permission', ?, true)", String.class, permission == null ? "" : permission);
                        var user=users.findByEnterpriseCodeAndEmployeeNo(enterpriseCode, auth.getName());
                    Boolean enterpriseEnabled=jdbc.queryForObject("SELECT enabled AND (trial_plan<>'TRIAL' OR trial_ends_at IS NULL OR trial_ends_at>CURRENT_TIMESTAMP) FROM enterprise WHERE code=?",Boolean.class,enterpriseCode);
                    if(user.isEmpty()||!user.get().isEnabled()||!Boolean.TRUE.equals(enterpriseEnabled)){
                            restoreContext(jdbc, previousEnterprise, previousEmployee, previousPermission, previousSystem);
                            if (ownsTransaction) transactionManager.rollback(transaction);
                            org.springframework.security.core.context.SecurityContextHolder.clearContext(); response.sendError(401); return;
                        }
                        jdbc.queryForObject("select set_config('smartinspect.system', ?, true)", String.class,
                                user.get().getRoles().contains(com.smartinspect.auth.Role.ADMIN) ? "true" : "false");
                        var roles=user.get().getRoles().stream().map(r->new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+r.name())).toList();
                        var refreshed = org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(auth.getName(),null,roles);
                        refreshed.setDetails(enterpriseCode);
                        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(refreshed);
                        if (permission != null && !(apiCredential ? apiScopes.contains(permission) : hasBusinessPermission(jdbc, enterpriseCode, auth.getName(), user.get().getRoles(), permission))) {
                            restoreContext(jdbc, previousEnterprise, previousEmployee, previousPermission, previousSystem);
                            if (ownsTransaction) transactionManager.rollback(transaction);
                            response.sendError(403); return;
                        }
                        requestTransactions.bind(transaction, ownsTransaction, enterpriseCode, auth.getName(),
                                permission == null ? "" : permission,
                                user.get().getRoles().contains(com.smartinspect.auth.Role.ADMIN) ? "true" : "false");
                        chain.doFilter(request,response);
                        if (response.getStatus()<400 && !"GET".equals(request.getMethod()) && !"HEAD".equals(request.getMethod())
                                && (isBusinessRoute(request.getRequestURI()) || request.getRequestURI().startsWith("/api/notifications"))) {
                            jdbc.update("INSERT INTO operation_audit(employee_no,http_method,request_path,response_status) VALUES (?,?,?,?)",
                                    auth.getName(),request.getMethod(),request.getRequestURI().substring(0,Math.min(512,request.getRequestURI().length())),response.getStatus());
                        }
                        if (ownsTransaction) requestTransactions.finish(true);
                        else restoreContext(jdbc, previousEnterprise, previousEmployee, previousPermission, previousSystem);
                    } catch (org.springframework.transaction.UnexpectedRollbackException failure) {
                        if (ownsTransaction) requestTransactions.finish(false);
                        if (ownsTransaction && transaction != null && !transaction.isCompleted()) transactionManager.rollback(transaction);
                        if (response.getStatus() < 400) throw failure;
                    } catch (java.io.IOException | jakarta.servlet.ServletException | RuntimeException failure) {
                        if (ownsTransaction) requestTransactions.finish(false);
                        if (ownsTransaction && transaction != null && !transaction.isCompleted()) transactionManager.rollback(transaction);
                        throw failure;
                    } finally {
                        requestTransactions.clear();
                    }
                }
            },org.springframework.security.web.authentication.AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(requests -> requests
                .requestMatchers("/api/auth/login", "/api/auth/csrf", "/api/platform/login", "/api/public/trial/**", "/actuator/health").permitAll()
                .requestMatchers("/api/platform/**").hasRole("PLATFORM")
                .requestMatchers("/api/org/**").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").authenticated()
                .anyRequest().authenticated())
            .build();
    }

    private static boolean isBusinessRoute(String path) {
        return path.startsWith("/api/admin/") || path.startsWith("/api/open/") || path.startsWith("/api/tasks/") || path.startsWith("/api/inspections/")
                || path.startsWith("/api/repairs") || path.startsWith("/api/equipment/") || path.startsWith("/api/ai/");
    }

    private static String businessPermission(String method, String path) {
        if (path.startsWith("/api/ai/knowledge/ask")) return "EQUIPMENT_READ";
        if (path.startsWith("/api/ai/metrics")) return "REPORT_READ";
        if (path.startsWith("/api/open/v1/equipment")) return "EQUIPMENT_READ";
        if (path.startsWith("/api/open/v1/inspections")) return "INSPECTION_READ";
        if (path.startsWith("/api/open/v1/repairs")) return "REPAIR_READ";
        if (path.startsWith("/api/open/v1/reports")) return "REPORT_READ";
        if (path.startsWith("/api/admin/stats")) return "REPORT_READ";
        if (path.startsWith("/api/admin/billing")) return "GET".equals(method) ? "REPORT_READ" : "ACCOUNT_MANAGE";
        if (path.startsWith("/api/admin/audit-logs")) return "REPORT_READ";
        if (path.startsWith("/api/admin/knowledge")) return "EQUIPMENT_READ";
        if (path.startsWith("/api/admin/accounts")) return "ACCOUNT_MANAGE";
        if (path.startsWith("/api/admin/demo")) return "EQUIPMENT_WRITE";
        if (path.startsWith("/api/admin/repairs")) return "GET".equals(method) ? "REPAIR_READ" : "REPAIR_WRITE";
        if (path.startsWith("/api/admin/inspections")) return "GET".equals(method) ? "INSPECTION_READ" : "INSPECTION_WRITE";
        if (path.startsWith("/api/admin/plans") || path.startsWith("/api/admin/tasks") || path.startsWith("/api/admin/schedule-failures")) return "GET".equals(method) ? "INSPECTION_READ" : "INSPECTION_WRITE";
        if (path.startsWith("/api/admin/equipment/") && path.contains("/inspection-items")) return "GET".equals(method) ? "INSPECTION_READ" : "INSPECTION_WRITE";
        if (path.startsWith("/api/admin/equipment/") && path.endsWith("/disable-impact")) return "EQUIPMENT_WRITE";
        if (path.startsWith("/api/admin/locations") || path.startsWith("/api/admin/categories") || path.startsWith("/api/admin/equipment"))
            return "GET".equals(method) ? "EQUIPMENT_READ" : "EQUIPMENT_WRITE";
        if (path.startsWith("/api/equipment/lookup")) return "EQUIPMENT_READ";
        if (path.startsWith("/api/equipment/") && path.endsWith("/history")) return "INSPECTION_READ";
        if (path.startsWith("/api/tasks/")) return "GET".equals(method) ? "INSPECTION_READ" : "INSPECTION_WRITE";
        if (path.startsWith("/api/inspections/")) return "GET".equals(method) ? "INSPECTION_READ" : "INSPECTION_WRITE";
        if (path.startsWith("/api/repairs")) return "GET".equals(method) ? "REPAIR_READ" : "REPAIR_WRITE";
        if (path.startsWith("/api/ai/")) return "REPAIR_READ";
        return null;
    }

    private record ApiCredentialIdentity(String enterprise,String employee,java.util.List<String> scopes,long id){}

    private static boolean hasBusinessPermission(JdbcTemplate jdbc, String enterprise, String employeeNo,
            java.util.Set<com.smartinspect.auth.Role> roles, String permission) {
        if (roles.contains(com.smartinspect.auth.Role.ADMIN)) return true;
        if ("default".equals(enterprise)) {
            boolean roleAllowed = switch (permission) {
                case "EQUIPMENT_READ" -> roles.contains(com.smartinspect.auth.Role.INSPECTOR) || roles.contains(com.smartinspect.auth.Role.TECHNICIAN);
                case "INSPECTION_READ", "INSPECTION_WRITE" -> roles.contains(com.smartinspect.auth.Role.INSPECTOR);
                case "REPAIR_READ", "REPAIR_WRITE" -> roles.contains(com.smartinspect.auth.Role.EMPLOYEE) || roles.contains(com.smartinspect.auth.Role.TECHNICIAN);
                default -> false;
            };
            if (roleAllowed) return true;
            String allowedRoles = switch (permission) {
                case "EQUIPMENT_READ" -> "('ADMIN','INSPECTOR','TECHNICIAN')";
                case "EQUIPMENT_WRITE", "REPORT_READ", "ACCOUNT_MANAGE" -> "('ADMIN')";
                case "INSPECTION_READ", "INSPECTION_WRITE" -> "('ADMIN','INSPECTOR')";
                case "REPAIR_READ", "REPAIR_WRITE" -> "('ADMIN','EMPLOYEE','TECHNICIAN')";
                default -> "('ADMIN')";
            };
            Boolean legacy = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM app_user u JOIN app_user_role ur ON ur.user_id=u.id WHERE u.enterprise_code=? AND u.employee_no=? AND ur.role IN " + allowedRoles + ")", Boolean.class, enterprise, employeeNo);
            if (Boolean.TRUE.equals(legacy)) return true;
        }
        Boolean granted = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM app_user u JOIN app_user_custom_role ur ON ur.user_id=u.id JOIN custom_role r ON r.id=ur.role_id JOIN custom_role_permission p ON p.role_id=r.id WHERE u.enterprise_code=? AND u.employee_no=? AND r.enterprise_code=? AND p.permission=?)", Boolean.class, enterprise, employeeNo, enterprise, permission);
        return Boolean.TRUE.equals(granted);
    }

    private static void restoreContext(JdbcTemplate jdbc, String enterprise, String employee, String permission, String system) {
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, enterprise == null ? "" : enterprise);
        jdbc.queryForObject("select set_config('smartinspect.employee_no', ?, true)", String.class, employee == null ? "" : employee);
        jdbc.queryForObject("select set_config('smartinspect.permission', ?, true)", String.class, permission == null ? "" : permission);
        jdbc.queryForObject("select set_config('smartinspect.system', ?, true)", String.class, system == null ? "" : system);
    }

    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(AppUserRepository users) {
        return employeeNo -> users.findByEmployeeNo(employeeNo)
            .map(user -> User.withUsername(user.getEmployeeNo()).password(user.getPasswordHash())
                .roles(user.getRoles().stream().map(Enum::name).toArray(String[]::new)).disabled(!user.isEnabled()).build())
            .orElseThrow(() -> new org.springframework.security.core.userdetails.UsernameNotFoundException("Account not found"));
    }
}





