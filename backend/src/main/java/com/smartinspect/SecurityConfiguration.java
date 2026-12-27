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

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AppUserRepository users) throws Exception {
        return http
            .csrf(org.springframework.security.config.Customizer.withDefaults())
            .securityContext(context -> context.securityContextRepository(new HttpSessionSecurityContextRepository()))
            .addFilterBefore(new org.springframework.web.filter.OncePerRequestFilter(){
                @Override protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response,jakarta.servlet.FilterChain chain) throws java.io.IOException,jakarta.servlet.ServletException {
                    var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                    if(auth!=null&&auth.isAuthenticated()&&!(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)){
                        var user=users.findByEmployeeNo(auth.getName());
                        if(user.isEmpty()||!user.get().isEnabled()){org.springframework.security.core.context.SecurityContextHolder.clearContext();response.sendError(401);return;}
                        var roles=user.get().getRoles().stream().map(r->new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+r.name())).toList();
                        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(auth.getName(),null,roles));
                    }
                    chain.doFilter(request,response);
                }
            },org.springframework.security.web.authentication.AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(requests -> requests
                .requestMatchers("/api/auth/login", "/api/auth/csrf", "/actuator/health").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .build();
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





