package com.smartinspect.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.transaction.annotation.Transactional
class FirstLoginTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void resetOnlyTheTestAdmin() {
        users.deleteAll();
        users.flush();
        users.save(new AppUser("admin", "Demo Administrator", encoder.encode("Initial-Admin-Password!"), java.util.Set.of(Role.ADMIN)));
    }

    @Test
    void bootstrapAdminMustChangePasswordAtFirstLogin() throws Exception {
        MvcResult login = mvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType("application/json")
                .content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Initial-Admin-Password!\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mustChangePassword").value(true))
            .andExpect(jsonPath("$.roles[0]").value("ADMIN"))
            .andReturn();

        mvc.perform(get("/api/auth/me").session((org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mustChangePassword").value(true));

        mvc.perform(post("/api/auth/password")
                .session((org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false))
                .with(csrf())
                .contentType("application/json")
                .content("{\"currentPassword\":\"Initial-Admin-Password!\",\"newPassword\":\"Changed-Admin-Password-2026!\"}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").session((org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mustChangePassword").value(false));
    }
}







