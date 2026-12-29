package com.smartinspect.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"smartinspect.platform.username=platform", "smartinspect.platform.password=Test-Platform-Password-2026!"})
@AutoConfigureMockMvc
class EnterpriseLoginTest {
    @Autowired MockMvc mvc;

    @Test
    void employeeLoginRequiresEnterpriseIdentifier() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"employeeNo\":\"admin\",\"password\":\"Initial-Admin-Password!\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void employeeCannotLoginToAnotherEnterpriseWithKnownCredentials() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"unknown-enterprise\",\"employeeNo\":\"admin\",\"password\":\"Initial-Admin-Password!\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void platformAdministratorCanOpenEnterpriseAndCannotAccessBusinessData() throws Exception {
        var login = mvc.perform(post("/api/platform/login").with(csrf()).contentType("application/json")
                .content("{\"username\":\"platform\",\"password\":\"Test-Platform-Password-2026!\"}"))
            .andExpect(status().isOk()).andReturn();
        var session = (org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(post("/api/platform/enterprises").session(session).with(csrf()).contentType("application/json")
                .content("{\"code\":\"enterprise-test-a\",\"name\":\"企业甲\",\"adminEmployeeNo\":\"a-admin\",\"adminName\":\"管理员甲\",\"adminPassword\":\"Initial-A-Password-2026!\"}"))
            .andExpect(status().isCreated());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/accounts").session(session))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"enterprise-test-a\",\"employeeNo\":\"a-admin\",\"password\":\"Initial-A-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void sameEmployeeNumberCanLoginIndependentlyInDifferentEnterprises() throws Exception {
        var platformLogin = mvc.perform(post("/api/platform/login").with(csrf()).contentType("application/json")
                .content("{\"username\":\"platform\",\"password\":\"Test-Platform-Password-2026!\"}"))
            .andExpect(status().isOk()).andReturn();
        var platform = (org.springframework.mock.web.MockHttpSession) platformLogin.getRequest().getSession(false);
        for (String code : java.util.List.of("same-no-a", "same-no-b")) {
            mvc.perform(post("/api/platform/enterprises").session(platform).with(csrf()).contentType("application/json")
                    .content("{\"code\":\"" + code + "\",\"name\":\"测试企业\",\"adminEmployeeNo\":\"shared-no\",\"adminName\":\"管理员\",\"adminPassword\":\"Initial-A-Password-2026!\"}"))
                .andExpect(status().isCreated());
            var login = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                    .content("{\"enterpriseCode\":\"" + code + "\",\"employeeNo\":\"shared-no\",\"password\":\"Initial-A-Password-2026!\"}"))
                .andExpect(status().isOk()).andReturn();
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/me")
                    .session((org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false)))
                .andExpect(status().isOk());
        }
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void defaultAdministratorCannotListAnotherEnterprisesAccounts() throws Exception {
        var platformLogin = mvc.perform(post("/api/platform/login").with(csrf()).contentType("application/json")
                .content("{\"username\":\"platform\",\"password\":\"Test-Platform-Password-2026!\"}"))
            .andExpect(status().isOk()).andReturn();
        mvc.perform(post("/api/platform/enterprises").session((org.springframework.mock.web.MockHttpSession) platformLogin.getRequest().getSession(false))
                .with(csrf()).contentType("application/json")
                .content("{\"code\":\"listing-isolation\",\"name\":\"其他企业\",\"adminEmployeeNo\":\"secret-employee\",\"adminName\":\"其他管理员\",\"adminPassword\":\"Initial-A-Password-2026!\"}"))
            .andExpect(status().isCreated());
        var login = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Initial-Admin-Password!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/accounts")
                .session((org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false)))
            .andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secret-employee"))));
    }
}
