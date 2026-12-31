package com.smartinspect.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"smartinspect.platform.username=platform", "smartinspect.platform.password=Test-Platform-Password-2026!", "smartinspect.registration.verification-code=Trial-Code-2026!"})
@AutoConfigureMockMvc
@Transactional
class OrganizationManagementTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    private MockHttpSession admin(String enterprise) throws Exception {
        var platform = mvc.perform(post("/api/platform/login").with(csrf()).contentType("application/json")
                .content("{\"username\":\"platform\",\"password\":\"Test-Platform-Password-2026!\"}"))
                .andExpect(status().isOk()).andReturn();
        mvc.perform(post("/api/platform/enterprises").session((MockHttpSession) platform.getRequest().getSession(false))
                .with(csrf()).contentType("application/json").content("{\"code\":\"" + enterprise + "\",\"name\":\"企业\",\"adminEmployeeNo\":\"admin\",\"adminName\":\"管理员\",\"adminPassword\":\"Initial-A-Password-2026!\"}"))
                .andExpect(status().isCreated());
        var result = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"" + enterprise + "\",\"employeeNo\":\"admin\",\"password\":\"Initial-A-Password-2026!\"}"))
                .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void departmentTreesAreIsolatedByEnterprise() throws Exception {
        var a = admin("dept-a");
        var b = admin("dept-b");
        mvc.perform(post("/api/org/departments").session(a).with(csrf()).contentType("application/json")
                .content("{\"name\":\"甲部门\"}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/org/departments").session(a)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("甲部门")));
        mvc.perform(get("/api/org/departments").session(b)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("甲部门"))));
    }

    @Test
    void administratorCanCreateScopedRoleAndAssignItToAnEmployee() throws Exception {
        var session = admin("role-a");
        var department = mvc.perform(post("/api/org/departments").session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"维修部\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number departmentId = com.jayway.jsonpath.JsonPath.read(department.getResponse().getContentAsString(), "$.id");
        var role = mvc.perform(post("/api/org/roles").session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"设备查看\",\"permissions\":[\"EQUIPMENT_READ\"],\"departmentIds\":[" + departmentId + "],\"locationIds\":[]}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.permissions[0]").value("EQUIPMENT_READ")).andReturn();
        Number roleId = com.jayway.jsonpath.JsonPath.read(role.getResponse().getContentAsString(), "$.id");
        mvc.perform(get("/api/org/roles").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(roleId.longValue()));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/roles/" + roleId)
                .session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"更新角色\",\"permissions\":[\"REPAIR_READ\"],\"departmentIds\":[" + departmentId + "],\"locationIds\":[]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.permissions[0]").value("REPAIR_READ"));
        mvc.perform(post("/api/org/accounts/admin/roles").session(session).with(csrf()).contentType("application/json")
                .content("{\"roleIds\":[" + roleId + "]}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/org/accounts/admin/roles").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(roleId.longValue()));
    }

    @Test
    void employeeCanBeAssignedOnlyToADepartmentInTheirEnterprise() throws Exception {
        var a = admin("assignment-a");
        var b = admin("assignment-b");
        var department = mvc.perform(post("/api/org/departments").session(a).with(csrf()).contentType("application/json")
                .content("{\"name\":\"归属部门\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number id = com.jayway.jsonpath.JsonPath.read(department.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/org/accounts/admin/department").session(b).with(csrf()).contentType("application/json")
                .content("{\"departmentId\":" + id + "}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/org/accounts/admin/department").session(a).with(csrf()).contentType("application/json")
                .content("{\"departmentId\":" + id + "}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.departmentId").value(id.longValue()));
    }

    @Test
    void departmentCanMoveButCannotBecomeItsOwnDescendant() throws Exception {
        var session = admin("move-a");
        var root = mvc.perform(post("/api/org/departments").session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"上级\"}")).andExpect(status().isCreated()).andReturn();
        Number rootId = com.jayway.jsonpath.JsonPath.read(root.getResponse().getContentAsString(), "$.id");
        var child = mvc.perform(post("/api/org/departments").session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"下级\",\"parentId\":" + rootId + "}"))
                .andExpect(status().isCreated()).andReturn();
        Number childId = com.jayway.jsonpath.JsonPath.read(child.getResponse().getContentAsString(), "$.id");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/departments/" + rootId)
                .session(session).with(csrf()).contentType("application/json").content("{\"name\":\"上级\",\"parentId\":" + childId + "}"))
            .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/departments/" + childId)
                .session(session).with(csrf()).contentType("application/json").content("{\"name\":\"平级\",\"parentId\":null}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("平级"));
    }

    @Test
    void initialEnterpriseAdministratorBelongsToADepartment() throws Exception {
        var session = admin("initial-department");
        mvc.perform(get("/api/org/accounts").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].employeeNo").value("admin"))
            .andExpect(jsonPath("$[0].departmentId").isNumber());
    }

    @Test
    void enterpriseAdministratorCreatesEmployeeInOwnDepartment() throws Exception {
        var session = admin("staff-creation");
        var departments = mvc.perform(get("/api/org/departments").session(session)).andExpect(status().isOk()).andReturn();
        Number departmentId = com.jayway.jsonpath.JsonPath.read(departments.getResponse().getContentAsString(), "$[0].id");
        String body = "{\"employeeNo\":\"worker\",\"name\":\"员工\",\"departmentId\":" + departmentId + "}";
        var created = mvc.perform(post("/api/org/accounts").session(session).with(csrf()).contentType("application/json").content(body))
            .andExpect(status().isCreated()).andReturn();
        String password = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.temporaryPassword");
        mvc.perform(post("/api/org/accounts").session(session).with(csrf()).contentType("application/json").content(body))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"staff-creation\",\"employeeNo\":\"worker\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void locationsBelongToEnterpriseAndCannotUseAnotherEnterprisesParent() throws Exception {
        var a = admin("location-a");
        var b = admin("location-b");
        var created = mvc.perform(post("/api/org/locations").session(a).with(csrf()).contentType("application/json")
                .content("{\"name\":\"甲区域\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number locationId = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/org/locations").session(b).with(csrf()).contentType("application/json")
                .content("{\"name\":\"越界区域\",\"parentId\":" + locationId + "}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/org/locations").session(b)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("甲区域"))));
        mvc.perform(get("/api/admin/locations").session(a)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("甲区域")));
        mvc.perform(get("/api/admin/locations").session(b)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("甲区域"))));
        var defaultLogin = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Initial-Admin-Password!\",\"channel\":\"ADMIN\"}"))
                .andExpect(status().isOk()).andReturn();
        mvc.perform(get("/api/admin/locations").session((MockHttpSession) defaultLogin.getRequest().getSession(false)))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("甲区域"))));
    }

    @Test
    void locationCanMoveInsideEnterpriseButCannotBecomeItsOwnDescendant() throws Exception {
        var session = admin("location-move");
        var root = mvc.perform(post("/api/org/locations").session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"区域上级\"}")).andExpect(status().isCreated()).andReturn();
        Number rootId = com.jayway.jsonpath.JsonPath.read(root.getResponse().getContentAsString(), "$.id");
        var child = mvc.perform(post("/api/org/locations").session(session).with(csrf()).contentType("application/json")
                .content("{\"name\":\"区域下级\",\"parentId\":" + rootId + "}")).andExpect(status().isCreated()).andReturn();
        Number childId = com.jayway.jsonpath.JsonPath.read(child.getResponse().getContentAsString(), "$.id");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/locations/" + rootId)
                .session(session).with(csrf()).contentType("application/json").content("{\"name\":\"区域上级\",\"parentId\":" + childId + "}"))
            .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/locations/" + childId)
                .session(session).with(csrf()).contentType("application/json").content("{\"name\":\"独立区域\",\"parentId\":null}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("独立区域"));
    }

    @Test
    void legacyCatalogEndpointsAreScopedToTheAuthenticatedEnterprise() throws Exception {
        var a = admin("catalog-tenant-a");
        var b = admin("catalog-tenant-b");
        mvc.perform(post("/api/admin/categories").session(a).with(csrf()).contentType("application/json")
                .content("{\"name\":\"租户分类\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/admin/categories").session(b).with(csrf()).contentType("application/json")
                .content("{\"name\":\"租户分类\"}")).andExpect(status().isCreated());
        mvc.perform(get("/api/admin/categories").session(a)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("租户分类"));
        mvc.perform(get("/api/admin/categories").session(b)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("租户分类"));
    }

    @Test
    void knowledgeAndAuditDataStayWithinAuthenticatedEnterprise() throws Exception {
        var a=admin("knowledge-tenant-a");var b=admin("knowledge-tenant-b");
        mvc.perform(post("/api/admin/knowledge").session(a).with(csrf()).contentType("application/json")
                .content("{\"type\":\"FAQ\",\"title\":\"甲企业检修问答\",\"keywords\":\"甲企业\",\"content\":\"甲企业内部内容\",\"active\":true}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/admin/knowledge").session(b).with(csrf()).contentType("application/json")
                .content("{\"type\":\"FAQ\",\"title\":\"乙企业检修问答\",\"keywords\":\"乙企业\",\"content\":\"乙企业内部内容\",\"active\":true}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/admin/knowledge").session(a)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("甲企业检修问答")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("乙企业检修问答"))));
        mvc.perform(get("/api/admin/knowledge").session(b)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("乙企业检修问答")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("甲企业检修问答"))));
        mvc.perform(get("/api/admin/audit-logs").session(a)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].employeeNo").value("admin"));
    }

    @Test
    void verifiedTrialRegistrationIsIdempotentlyRejectedAndPlatformDisableEndsSessions() throws Exception {
        mvc.perform(post("/api/public/trial").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"trial-lab\",\"enterpriseName\":\"Trial Lab\",\"contactEmail\":\"admin@example.com\",\"adminEmployeeNo\":\"trial-admin\",\"adminName\":\"Trial Admin\",\"adminPassword\":\"Trial-Admin-Password-2026!\",\"verificationCode\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
        String registration="{\"enterpriseCode\":\"trial-lab\",\"enterpriseName\":\"Trial Lab\",\"contactEmail\":\"admin@example.com\",\"adminEmployeeNo\":\"trial-admin\",\"adminName\":\"Trial Admin\",\"adminPassword\":\"Trial-Admin-Password-2026!\",\"verificationCode\":\"Trial-Code-2026!\"}";
        mvc.perform(post("/api/public/trial").with(csrf()).contentType("application/json").content(registration))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.trialDays").value(14)).andExpect(jsonPath("$.deviceLimit").value(25));
        mvc.perform(post("/api/public/trial").with(csrf()).contentType("application/json").content(registration)).andExpect(status().isConflict());
        var loginResult=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"trial-lab\",\"employeeNo\":\"trial-admin\",\"password\":\"Trial-Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn();MockHttpSession tenantSession=(MockHttpSession)loginResult.getRequest().getSession(false);
        var platform=mvc.perform(post("/api/platform/login").with(csrf()).contentType("application/json").content("{\"username\":\"platform\",\"password\":\"Test-Platform-Password-2026!\"}"))
            .andExpect(status().isOk()).andReturn();
        mvc.perform(post("/api/platform/enterprises/trial-lab/disable").session((MockHttpSession)platform.getRequest().getSession(false)).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(get("/api/admin/categories").session(tenantSession)).andExpect(status().isUnauthorized());
    }

    @Test
    void planQuotaStopsNewAccountsAndBillingSettlementIsOnlySimulated() throws Exception {
        var session=admin("billing-co");
        mvc.perform(get("/api/admin/billing/plans").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/admin/billing/usage").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.plan").value("TRIAL")).andExpect(jsonPath("$.users").value(1));
        mvc.perform(post("/api/admin/billing/plan").session(session).with(csrf()).contentType("application/json").content("{\"planCode\":\"BASIC\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.deviceLimit").value(100)).andExpect(jsonPath("$.aiLimit").value(1000));
        mvc.perform(post("/api/admin/billing/invoices/current").session(session).with(csrf()).contentType("application/json").content("{}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DUE"));
        var first=mvc.perform(post("/api/admin/billing/invoices/current").session(session).with(csrf()).contentType("application/json").content("{}"))
            .andExpect(status().isOk()).andReturn();Number invoiceId=com.jayway.jsonpath.JsonPath.read(first.getResponse().getContentAsString(),"$.id");
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code','billing-co',true)",String.class);jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);jdbc.update("update enterprise set trial_user_limit=1 where code='billing-co'");
        mvc.perform(post("/api/admin/accounts").session(session).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"blocked-worker\",\"name\":\"Quota Worker\",\"roles\":[\"EMPLOYEE\"]}"))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/admin/billing/invoices/"+invoiceId+"/simulate-settle").session(session).with(csrf()).contentType("application/json").content("{}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SIMULATED_PAID"));
        mvc.perform(get("/api/admin/billing/invoices").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void businessReadsRequireOneRoleWithPermissionAndBothMatchingScopes() throws Exception {
        var admin = admin("scoped-enterprise");
        var departments = mvc.perform(get("/api/org/departments").session(admin)).andExpect(status().isOk()).andReturn();
        Number defaultDepartment = com.jayway.jsonpath.JsonPath.read(departments.getResponse().getContentAsString(), "$[0].id");
        var inScopeDepartmentResult = mvc.perform(post("/api/org/departments").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"授权部门\"}")).andExpect(status().isCreated()).andReturn();
        Number inScopeDepartment = com.jayway.jsonpath.JsonPath.read(inScopeDepartmentResult.getResponse().getContentAsString(), "$.id");
        var outsideDepartmentResult = mvc.perform(post("/api/org/departments").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"未授权部门\"}")).andExpect(status().isCreated()).andReturn();
        Number outsideDepartment = com.jayway.jsonpath.JsonPath.read(outsideDepartmentResult.getResponse().getContentAsString(), "$.id");
        var inScopeLocationResult = mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"授权区域\"}")).andExpect(status().isCreated()).andReturn();
        Number inScopeLocation = com.jayway.jsonpath.JsonPath.read(inScopeLocationResult.getResponse().getContentAsString(), "$.id");
        var outsideLocationResult = mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"未授权区域\"}")).andExpect(status().isCreated()).andReturn();
        Number outsideLocation = com.jayway.jsonpath.JsonPath.read(outsideLocationResult.getResponse().getContentAsString(), "$.id");
        var locationGroupResult = mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"授权区域组\"}")).andExpect(status().isCreated()).andReturn();
        Number locationGroup = com.jayway.jsonpath.JsonPath.read(locationGroupResult.getResponse().getContentAsString(), "$.id");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/locations/" + inScopeLocation)
                .session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"授权区域\",\"parentId\":" + locationGroup + "}"))
            .andExpect(status().isOk());
        var categoryResult = mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"授权设备分类\"}")).andExpect(status().isCreated()).andReturn();
        Number category = com.jayway.jsonpath.JsonPath.read(categoryResult.getResponse().getContentAsString(), "$.id");
        var firstUser = mvc.perform(post("/api/org/accounts").session(admin).with(csrf()).contentType("application/json")
                .content("{\"employeeNo\":\"scoped-in\",\"name\":\"授权员工\",\"departmentId\":" + inScopeDepartment + "}"))
            .andExpect(status().isCreated()).andReturn();
        String firstPassword = com.jayway.jsonpath.JsonPath.read(firstUser.getResponse().getContentAsString(), "$.temporaryPassword");
        var secondUser = mvc.perform(post("/api/org/accounts").session(admin).with(csrf()).contentType("application/json")
                .content("{\"employeeNo\":\"scoped-out\",\"name\":\"未授权员工\",\"departmentId\":" + outsideDepartment + "}"))
            .andExpect(status().isCreated()).andReturn();
        mvc.perform(post("/api/admin/accounts/scoped-out/roles").session(admin).with(csrf()).contentType("application/json")
                .content("{\"roles\":[\"EMPLOYEE\",\"INSPECTOR\"],\"reason\":\"初始测试角色\"}"))
            .andExpect(status().isOk());
        var inDeviceResult = mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json")
                .content("{\"code\":\"SCOPED-IN\",\"name\":\"范围内设备\",\"categoryId\":" + category + ",\"locationId\":" + inScopeLocation + ",\"ownerEmployeeNo\":\"scoped-in\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number inDevice = com.jayway.jsonpath.JsonPath.read(inDeviceResult.getResponse().getContentAsString(), "$.id");
        var outDeviceResult = mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json")
                .content("{\"code\":\"SCOPED-OUT\",\"name\":\"范围外设备\",\"categoryId\":" + category + ",\"locationId\":" + outsideLocation + ",\"ownerEmployeeNo\":\"scoped-out\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number outDevice = com.jayway.jsonpath.JsonPath.read(outDeviceResult.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/admin/equipment/" + inDevice + "/inspection-items").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"检查项\",\"standard\":\"正常\",\"sortOrder\":1}")).andExpect(status().isCreated());
        mvc.perform(post("/api/admin/equipment/" + outDevice + "/inspection-items").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"检查项\",\"standard\":\"正常\",\"sortOrder\":1}")).andExpect(status().isCreated());
        var role = mvc.perform(post("/api/org/roles").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"设备读写范围\",\"permissions\":[\"EQUIPMENT_READ\",\"EQUIPMENT_WRITE\",\"INSPECTION_READ\",\"INSPECTION_WRITE\"],\"departmentIds\":[" + inScopeDepartment + "],\"locationIds\":[" + locationGroup + "]}"))
            .andExpect(status().isCreated()).andReturn();
        Number roleId = com.jayway.jsonpath.JsonPath.read(role.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/org/accounts/scoped-in/roles").session(admin).with(csrf()).contentType("application/json")
                .content("{\"roleIds\":[" + roleId + "]}"))
            .andExpect(status().isOk());
        String today = java.time.LocalDate.now().toString();
        var plan = mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"范围巡检计划\",\"frequency\":\"DAILY\",\"weekdays\":[1,2,3,4,5,6,7],\"validFrom\":\"" + today + "\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"scoped-in\",\"equipmentIds\":[" + inDevice + "," + outDevice + "]}"))
            .andExpect(status().isCreated()).andReturn();
        Number planId = com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/admin/plans/" + planId + "/publish?fromDate=" + today + "&throughDate=" + today).session(admin).with(csrf()))
            .andExpect(status().isOk());
        var generatedTasks = mvc.perform(get("/api/admin/tasks").session(admin).param("date", today)).andExpect(status().isOk()).andReturn();
        java.util.List<java.util.Map<String,Object>> generated = com.jayway.jsonpath.JsonPath.read(generatedTasks.getResponse().getContentAsString(), "$[*]");
        Number inTask = (Number) generated.stream().filter(task -> "SCOPED-IN".equals(task.get("equipmentCode"))).findFirst().orElseThrow().get("id");
        mvc.perform(post("/api/admin/tasks/" + inTask + "/transfer").session(admin).with(csrf()).contentType("application/json")
                .content("{\"employeeNo\":\"scoped-out\",\"reason\":\"测试范围限制\"}"))
            .andExpect(status().isForbidden());
        var workerLogin = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"scoped-enterprise\",\"employeeNo\":\"scoped-in\",\"password\":\"" + firstPassword + "\"}"))
            .andExpect(status().isOk()).andReturn();
        MockHttpSession worker = (MockHttpSession) workerLogin.getRequest().getSession(false);
        mvc.perform(post("/api/admin/plans").session(worker).with(csrf()).contentType("application/json")
                .content("{\"name\":\"范围内员工创建计划\",\"frequency\":\"DAILY\",\"weekdays\":[1,2,3,4,5,6,7],\"validFrom\":\"" + today + "\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"scoped-in\",\"equipmentIds\":[" + inDevice + "]}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/admin/equipment").session(worker)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("SCOPED-OUT"))))
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].code").value("SCOPED-IN"));
        mvc.perform(get("/api/admin/locations").session(worker)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2)).andExpect(content().string(org.hamcrest.Matchers.containsString("授权区域组")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("授权区域")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("未授权区域"))));
        mvc.perform(post("/api/admin/locations").session(worker).with(csrf()).contentType("application/json")
                .content("{\"name\":\"员工新建子区域\",\"parentId\":" + locationGroup + "}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/admin/locations").session(worker)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("员工新建子区域")));
        mvc.perform(get("/api/tasks/mine").session(worker).param("date", today)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].equipmentCode").value("SCOPED-IN"));
        mvc.perform(post("/api/admin/accounts/scoped-out/roles").session(admin).with(csrf()).contentType("application/json")
                .content("{\"roles\":[\"EMPLOYEE\",\"INSPECTOR\"],\"reason\":\"接收巡检任务\"}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/admin/accounts/scoped-in/handover").session(admin).with(csrf()).contentType("application/json")
                .content("{\"inspector\":\"scoped-out\",\"owner\":\"scoped-out\",\"reason\":\"设备部门归属变化\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.equipment").value(1));
        mvc.perform(get("/api/admin/equipment").session(worker)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/tasks/mine").session(worker).param("date", today)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/org/locations/" + inScopeLocation)
                .session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"授权区域\",\"parentId\":null}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/admin/equipment").session(worker)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/tasks/mine").session(worker).param("date", today)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/admin/equipment").session(worker).with(csrf()).contentType("application/json")
                .content("{\"code\":\"SCOPED-NEW\",\"name\":\"已移出授权范围的设备\",\"categoryId\":" + category + ",\"locationId\":" + inScopeLocation + ",\"ownerEmployeeNo\":\"scoped-in\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/equipment").session(worker).with(csrf()).contentType("application/json")
                .content("{\"code\":\"SCOPED-OUT-WRITE\",\"name\":\"范围外设备\",\"categoryId\":" + category + ",\"locationId\":" + outsideLocation + ",\"ownerEmployeeNo\":\"scoped-in\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void roleScopeAndAssignmentsCannotReferenceAnotherEnterprise() throws Exception {
        var a = admin("role-boundary-a");
        var b = admin("role-boundary-b");
        var department = mvc.perform(post("/api/org/departments").session(a).with(csrf()).contentType("application/json")
                .content("{\"name\":\"甲部门\"}")).andExpect(status().isCreated()).andReturn();
        Number departmentId = com.jayway.jsonpath.JsonPath.read(department.getResponse().getContentAsString(), "$.id");
        var role = mvc.perform(post("/api/org/roles").session(a).with(csrf()).contentType("application/json")
                .content("{\"name\":\"甲角色\",\"permissions\":[\"EQUIPMENT_READ\"],\"departmentIds\":[" + departmentId + "],\"locationIds\":[]}"))
                .andExpect(status().isCreated()).andReturn();
        Number roleId = com.jayway.jsonpath.JsonPath.read(role.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/org/roles").session(b).with(csrf()).contentType("application/json")
                .content("{\"name\":\"越界角色\",\"permissions\":[\"EQUIPMENT_READ\"],\"departmentIds\":[" + departmentId + "],\"locationIds\":[]}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/org/accounts/admin/roles").session(b).with(csrf()).contentType("application/json")
                .content("{\"roleIds\":[" + roleId + "]}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void personnelManagementRequiresAccountPermissionAndMatchingDepartmentScope() throws Exception {
        var admin=admin("account-scope");
        var inside=mvc.perform(post("/api/org/departments").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"人员授权部门\"}")).andExpect(status().isCreated()).andReturn();
        Number insideId=com.jayway.jsonpath.JsonPath.read(inside.getResponse().getContentAsString(),"$.id");
        var outside=mvc.perform(post("/api/org/departments").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"人员未授权部门\"}")).andExpect(status().isCreated()).andReturn();
        Number outsideId=com.jayway.jsonpath.JsonPath.read(outside.getResponse().getContentAsString(),"$.id");
        var managerResult=mvc.perform(post("/api/org/accounts").session(admin).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"account-manager\",\"name\":\"部门管理员\",\"departmentId\":"+insideId+"}" )).andExpect(status().isCreated()).andReturn();
        String managerPassword=com.jayway.jsonpath.JsonPath.read(managerResult.getResponse().getContentAsString(),"$.temporaryPassword");
        mvc.perform(post("/api/org/accounts").session(admin).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"inside-person\",\"name\":\"范围内人员\",\"departmentId\":"+insideId+"}" )).andExpect(status().isCreated());
        mvc.perform(post("/api/org/accounts").session(admin).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"outside-person\",\"name\":\"范围外人员\",\"departmentId\":"+outsideId+"}" )).andExpect(status().isCreated());
        var role=mvc.perform(post("/api/org/roles").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"部门账号管理\",\"permissions\":[\"ACCOUNT_MANAGE\"],\"departmentIds\":["+insideId+"],\"locationIds\":[]}" )).andExpect(status().isCreated()).andReturn();
        Number roleId=com.jayway.jsonpath.JsonPath.read(role.getResponse().getContentAsString(),"$.id");
        mvc.perform(post("/api/org/accounts/account-manager/roles").session(admin).with(csrf()).contentType("application/json").content("{\"roleIds\":["+roleId+"]}" )).andExpect(status().isOk());
        var login=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"account-scope\",\"employeeNo\":\"account-manager\",\"password\":\""+managerPassword+"\"}" )).andExpect(status().isOk()).andReturn();
        MockHttpSession manager=(MockHttpSession)login.getRequest().getSession(false);
        mvc.perform(get("/api/admin/accounts").session(manager)).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("inside-person"))).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("outside-person"))));
        mvc.perform(post("/api/admin/accounts/inside-person/reset-password").session(manager).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/admin/accounts/outside-person/reset-password").session(manager).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/accounts").session(manager).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"new-inside\",\"name\":\"新员工\",\"roles\":[\"EMPLOYEE\"],\"departmentId\":"+insideId+"}" )).andExpect(status().isCreated());
        mvc.perform(post("/api/admin/accounts").session(manager).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"new-outside\",\"name\":\"越界员工\",\"roles\":[\"EMPLOYEE\"],\"departmentId\":"+outsideId+"}" )).andExpect(status().isForbidden());
    }
}
