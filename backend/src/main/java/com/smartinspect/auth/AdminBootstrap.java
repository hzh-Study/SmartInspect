package com.smartinspect.auth;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.security.SecureRandom;
import java.util.Base64;

@Configuration
class AdminBootstrap {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    ApplicationRunner createInitialAdmin(AppUserRepository users, PasswordEncoder encoder,
            org.springframework.core.env.Environment environment) {
        return args -> {
            String employeeNo = environment.getProperty("smartinspect.bootstrap.employee-no", "admin");
            if (users.existsByEmployeeNo(employeeNo)) return;
            String configured = environment.getProperty("smartinspect.bootstrap.password");
            String password = configured == null || configured.isBlank() ? randomPassword() : configured;
            String name = environment.getProperty("smartinspect.bootstrap.name", "System Administrator");
            users.save(new AppUser(employeeNo, name, encoder.encode(password), java.util.Set.of(Role.ADMIN)));
            log.warn("Initial administrator created. employeeNo={}; temporary password={}; change it at first login.", employeeNo, password);
        };
    }

    private String randomPassword() {
        byte[] value = new byte[24];
        new SecureRandom().nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }
}

