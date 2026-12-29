package com.smartinspect.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.transaction.annotation.Transactional
class AccountManagementTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired com.smartinspect.catalog.EquipmentRepository equipment;
    @Autowired com.smartinspect.catalog.DeviceCategoryRepository categories;
    @Autowired com.smartinspect.catalog.FacilityLocationRepository locations;
    @Autowired AccountAuditRepository audit;

    @BeforeEach
    void resetTestAccounts() {
        users.deleteAll();
        users.flush();
        users.save(new AppUser("admin", "Demo Administrator", encoder.encode("Initial-Admin-Password!"), java.util.Set.of(Role.ADMIN)));
    }

    @Test
    void adminCreatesMultiRoleAccountAndEmployeeCannotOpenAdminApi() throws Exception {
        MockHttpSession adminSession = login("admin", "Initial-Admin-Password!", "ADMIN");
        MvcResult created = mvc.perform(post("/api/admin/accounts").session(adminSession).with(csrf())
                .contentType("application/json")
                .content("{\"employeeNo\":\"staff-01\",\"name\":\"巡检员工\",\"roles\":[\"EMPLOYEE\",\"INSPECTOR\"]}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.account.roles.length()").value(2))
            .andExpect(jsonPath("$.account.mustChangePassword").value(true))
            .andReturn();
        String temporaryPassword = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.temporaryPassword");

        MockHttpSession employeeSession = login("staff-01", temporaryPassword, "MOBILE");
        mvc.perform(post("/api/admin/accounts").session(employeeSession).with(csrf())
                .contentType("application/json")
                .content("{\"employeeNo\":\"staff-02\",\"name\":\"未授权\",\"roles\":[\"EMPLOYEE\"]}"))
            .andExpect(status().isForbidden());

        MvcResult reset = mvc.perform(post("/api/admin/accounts/staff-01/reset-password").session(adminSession).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mustChangePassword").value(true))
            .andReturn();
        String resetPassword = com.jayway.jsonpath.JsonPath.read(reset.getResponse().getContentAsString(), "$.temporaryPassword");
        login("staff-01", resetPassword, "MOBILE");
    }

    @Test void disabledAccountLosesExistingSessionAndLastAdminCannotBeDisabled() throws Exception {
        users.save(new AppUser("staff", "员工", encoder.encode("Employee-Password-2026!"), java.util.Set.of(Role.EMPLOYEE)));
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN"), staff=login("staff","Employee-Password-2026!","MOBILE");
        mvc.perform(post("/api/admin/accounts/admin/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"测试\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/admin/accounts/staff/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"离职\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/lookup").param("code","ANY").session(staff)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"staff\",\"password\":\"Employee-Password-2026!\",\"channel\":\"MOBILE\"}")).andExpect(status().isUnauthorized());
    }
    @Test void roleChangesApplyToExistingSessionsAndProtectLastAdministrator() throws Exception {
        users.save(new AppUser("staff", "员工", encoder.encode("Employee-Password-2026!"), java.util.Set.of(Role.EMPLOYEE,Role.INSPECTOR)));
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN"), staff=login("staff","Employee-Password-2026!","MOBILE");
        mvc.perform(post("/api/admin/accounts/admin/roles").session(admin).with(csrf()).contentType("application/json").content("{\"roles\":[\"EMPLOYEE\"],\"reason\":\"调整\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/admin/accounts/staff/roles").session(admin).with(csrf()).contentType("application/json").content("{\"roles\":[\"EMPLOYEE\"],\"reason\":\"调整\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/ANY/history").session(staff)).andExpect(status().isForbidden());
    }
    @Test
    void equipmentOwnerMustHandoverBeforeRoleChangeAndDisable() throws Exception {
        String suffix=Long.toString(System.nanoTime());
        users.save(new AppUser("owner-staff-"+suffix,"设备责任人",encoder.encode("Owner-Password-2026!"),java.util.Set.of(Role.EMPLOYEE,Role.INSPECTOR)));
        users.save(new AppUser("owner-replacement-"+suffix,"接手人",encoder.encode("Owner-Password-2026!"),java.util.Set.of(Role.EMPLOYEE)));
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN");
        var category=mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"责任分类-"+suffix+"\"}"))
            .andExpect(status().isCreated()).andReturn();
        var location=mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"责任位置-"+suffix+"\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number categoryId=com.jayway.jsonpath.JsonPath.read(category.getResponse().getContentAsString(), "$.id");
        Number locationId=com.jayway.jsonpath.JsonPath.read(location.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json")
                .content("{\"code\":\"OWNER-"+suffix+"\",\"name\":\"责任设备\",\"categoryId\":"+categoryId+",\"locationId\":"+locationId+",\"ownerEmployeeNo\":\"owner-staff-"+suffix+"\"}"))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/admin/accounts/owner-staff-"+suffix+"/disable").session(admin).with(csrf())
                .contentType("application/json").content("{\"reason\":\"离职\"}"))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/admin/accounts/owner-staff-"+suffix+"/roles").session(admin).with(csrf())
                .contentType("application/json").content("{\"roles\":[\"EMPLOYEE\"],\"reason\":\"调整角色\"}"))
            .andExpect(status().isConflict());

        mvc.perform(post("/api/admin/accounts/owner-staff-"+suffix+"/handover").session(admin).with(csrf())
                .contentType("application/json").content("{\"owner\":\"owner-replacement-"+suffix+"\",\"reason\":\"离职交接\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.equipment").value(1));
        mvc.perform(post("/api/admin/accounts/owner-staff-"+suffix+"/roles").session(admin).with(csrf())
                .contentType("application/json").content("{\"roles\":[\"EMPLOYEE\"],\"reason\":\"调整角色\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.roles.length()").value(1));
        mvc.perform(post("/api/admin/accounts/owner-staff-"+suffix+"/disable").session(admin).with(csrf())
                .contentType("application/json").content("{\"reason\":\"离职\"}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/admin/equipment/search").param("q", "OWNER-"+suffix).session(admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].ownerEmployeeNo").value("owner-replacement-"+suffix));
        org.assertj.core.api.Assertions.assertThat(audit.findAll())
            .filteredOn(a->a.getEmployeeNo().equals("owner-staff-"+suffix))
            .extracting(AccountAudit::getAction)
            .contains("HANDOVER","ROLES","DISABLE");
    }

    private MockHttpSession login(String employeeNo, String password, String channel) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf())
                .contentType("application/json")
                .content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"" + employeeNo + "\",\"password\":\"" + password + "\",\"channel\":\"" + channel + "\"}"))
            .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}

