package com.smartinspect.catalog;

import com.smartinspect.ai.AiTextProvider;
import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
import com.smartinspect.ai.AiTextProvider;
import com.smartinspect.repairs.RepairOrder;
import com.smartinspect.repairs.RepairOrderRepository;
import com.smartinspect.catalog.DeviceCategory;
import com.smartinspect.catalog.DeviceCategoryRepository;
import com.smartinspect.catalog.FacilityLocation;
import com.smartinspect.catalog.FacilityLocationRepository;
import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import java.time.OffsetDateTime;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties={"smartinspect.webhooks.encryption-key=integration-test-webhook-encryption-key","smartinspect.registration.verification-code=integration-test-registration-code"}) @AutoConfigureMockMvc @org.springframework.transaction.annotation.Transactional
class AiAssistantTest {
    @Autowired MockMvc mvc;@Autowired AppUserRepository users;@Autowired PasswordEncoder encoder;@Autowired KnowledgeArticleRepository articles;@Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;@Autowired EquipmentRepository equipment;@Autowired DeviceCategoryRepository categories;@Autowired FacilityLocationRepository locations;@Autowired RepairOrderRepository repairs;
    @MockitoBean AiTextProvider provider;
    @BeforeEach void prepare(){jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);repairs.deleteAll();equipment.deleteAll();categories.deleteAll();locations.deleteAll();articles.deleteAll();users.deleteAll();users.flush();users.save(new AppUser("admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.ADMIN)));users.save(new AppUser("tech","Technician",encoder.encode("Tech-Password-2026!"),Set.of(Role.EMPLOYEE,Role.TECHNICIAN)));users.save(new AppUser("employee","Employee",encoder.encode("Employee-Password-2026!"),Set.of(Role.EMPLOYEE)));articles.save(new KnowledgeArticle("default","FAQ",null,"Pump vibration","pump vibration","Check the coupling and bearing.","admin"));}
    @Test void configuredAssistantReturnsOnlyCitedTenantEvidenceAndAccountsUsage()throws Exception{
        when(provider.configured()).thenReturn(true);when(provider.model()).thenReturn("test-model");when(provider.complete(org.mockito.ArgumentMatchers.anyString(),org.mockito.ArgumentMatchers.anyString(),org.mockito.ArgumentMatchers.anyString())).thenReturn("Check the coupling and bearing; ask a qualified technician to verify.");
        var login=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn();MockHttpSession session=(MockHttpSession)login.getRequest().getSession(false);
        long previousUsage=jdbc.queryForObject("SELECT COALESCE(sum(units),0) FROM ai_usage_event WHERE enterprise_code='default'",Long.class);
        mvc.perform(post("/api/ai/knowledge/ask").session(session).with(csrf()).contentType("application/json").content("{\"question\":\"pump vibration\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.generated").value(true)).andExpect(jsonPath("$.provider").value("test-model"))
            .andExpect(jsonPath("$.citations[0].title").value("Pump vibration"));
        mvc.perform(get("/api/admin/billing/usage").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.aiUnits").value(previousUsage+1));
    }
    @Test void workAssistantDraftDoesNotWriteUntilTechnicianSubmitsTheExistingCompletionForm()throws Exception{
        var equipmentCategory=categories.save(new DeviceCategory("泵类"));var location=locations.save(new FacilityLocation("Zone A",null));var pump=equipment.save(new Equipment("PUMP-AI","排水泵",equipmentCategory,location));
        RepairOrder repair=new RepairOrder("R-AI-001",pump,"admin","泵体振动",null,OffsetDateTime.now());repair.assign("tech");repair.accept();repairs.saveAndFlush(repair);
        when(provider.configured()).thenReturn(true);when(provider.model()).thenReturn("test-model");when(provider.complete(org.mockito.ArgumentMatchers.anyString(),org.mockito.ArgumentMatchers.anyString(),org.mockito.ArgumentMatchers.anyString())).thenReturn("核对联轴器后更换磨损件");
        MockHttpSession technician=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"tech\",\"password\":\"Tech-Password-2026!\",\"channel\":\"MINI_PROGRAM\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        mvc.perform(post("/api/ai/work-orders/R-AI-001/draft").session(technician).with(csrf()).contentType("application/json").content("{\"kind\":\"REPORT\",\"cause\":\"振动偏大\",\"resolution\":\"更换轴承\",\"parts\":\"轴承\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.generated").value(true)).andExpect(jsonPath("$.draft").value("核对联轴器后更换磨损件"));
        mvc.perform(get("/api/repairs/R-AI-001/work").session(technician)).andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().json("[]"));
        mvc.perform(post("/api/repairs/R-AI-001/complete").session(technician).with(csrf()).contentType("application/json").content("{\"version\":0,\"cause\":\"振动偏大\",\"resolution\":\"核对联轴器后更换磨损件\",\"parts\":\"轴承\",\"summary\":\"泵体振动维修摘要\",\"classification\":\"机械部件/轴承\",\"minutes\":45}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_ACCEPTANCE"));
        mvc.perform(get("/api/repairs/R-AI-001/work").session(technician)).andExpect(status().isOk()).andExpect(jsonPath("$[0].summary").value("泵体振动维修摘要")).andExpect(jsonPath("$[0].classification").value("机械部件/轴承"));
        org.mockito.Mockito.verify(provider).complete(org.mockito.ArgumentMatchers.contains("维修报告"),org.mockito.ArgumentMatchers.contains("振动偏大"),org.mockito.ArgumentMatchers.anyString());
    }
    @Test void invalidWorkAssistantDraftKindDoesNotReserveAiUsage()throws Exception{
        var pump=equipment.save(new Equipment("PUMP-AI-INVALID", "排水泵", categories.save(new DeviceCategory("泵类")), locations.save(new FacilityLocation("Zone C",null))));
        RepairOrder repair=new RepairOrder("R-AI-INVALID",pump,"admin","泵体振动",null,OffsetDateTime.now());repair.assign("tech");repair.accept();repairs.saveAndFlush(repair);
        when(provider.configured()).thenReturn(true);
        MockHttpSession technician=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"tech\",\"password\":\"Tech-Password-2026!\",\"channel\":\"MINI_PROGRAM\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        long previous=jdbc.queryForObject("SELECT COALESCE(sum(units),0) FROM ai_usage_event WHERE enterprise_code='default'",Long.class);
        mvc.perform(post("/api/ai/work-orders/R-AI-INVALID/draft").session(technician).with(csrf()).contentType("application/json").content("{\"kind\":\"BOGUS\",\"cause\":\"振动偏大\",\"resolution\":\"更换轴承\",\"parts\":\"轴承\"}"))
            .andExpect(status().isBadRequest());
        org.junit.jupiter.api.Assertions.assertEquals(previous,jdbc.queryForObject("SELECT COALESCE(sum(units),0) FROM ai_usage_event WHERE enterprise_code='default'",Long.class));
    }
    @Test void naturalLanguageMetricsOnlyUseTheReportReadPermissionAndReturnScopedChartData()throws Exception{
        var pump=equipment.save(new Equipment("PUMP-HOT","高频报修泵",categories.save(new DeviceCategory("泵类")),locations.save(new FacilityLocation("Zone B",null))));
        for(int i=0;i<3;i++)repairs.save(new RepairOrder("R-HOT-"+i,pump,"admin","repeat fault",null,OffsetDateTime.now().minusMinutes(i)));
        equipment.flush();repairs.flush();
        MockHttpSession admin=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        mvc.perform(post("/api/ai/metrics/ask?from=2026-01-01&to=2026-01-31").session(admin).with(csrf()).contentType("application/json").content("{\"question\":\"设备状态\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.answered").value(true)).andExpect(jsonPath("$.from").value("2026-01-01")).andExpect(jsonPath("$.chart[0].label").value("正常"));
        String now=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).toString();String month=now.substring(0,7)+"-01";
        mvc.perform(post("/api/ai/metrics/ask?from="+month+"&to="+now).session(admin).with(csrf()).contentType("application/json").content("{\"question\":\"高频报修设备\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.chart[0].label").value("PUMP-HOT")).andExpect(jsonPath("$.chart[0].value").value(3));
        mvc.perform(post("/api/ai/metrics/ask?from=2026-01-01&to=2026-01-14").session(admin).with(csrf()).contentType("application/json").content("{\"question\":\"巡检完成率趋势\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("趋势")))
            .andExpect(jsonPath("$.chart.length()").value(2)).andExpect(jsonPath("$.chart[0].label").value("2026-01-01–2026-01-07"));
        MockHttpSession technician=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"tech\",\"password\":\"Tech-Password-2026!\",\"channel\":\"MINI_PROGRAM\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        mvc.perform(post("/api/ai/diagnose").session(technician).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-HOT\",\"description\":\"unrelated quasar fault 817\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.generated").value(false)).andExpect(jsonPath("$.citations.length()").value(1)).andExpect(jsonPath("$.citations[0].type").value("FAQ"));
        mvc.perform(post("/api/ai/metrics/ask").session(technician).with(csrf()).contentType("application/json").content("{\"question\":\"设备状态\"}" )).andExpect(status().isForbidden());
    }
    @Test void tenantAdminDiagnosisCanUseOnlyThatTenantsRepairHistory()throws Exception{
        mvc.perform(post("/api/public/trial").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"tenant-review\",\"enterpriseName\":\"Tenant Review\",\"adminEmployeeNo\":\"tenant-admin\",\"adminName\":\"Tenant Admin\",\"contactEmail\":\"tenant@example.test\",\"adminPassword\":\"Tenant-Admin-Password-2026!\",\"verificationCode\":\"integration-test-registration-code\"}"))
            .andExpect(status().isCreated());
        String tenant="tenant-review";jdbc.queryForObject("select set_config('smartinspect.enterprise_code',?,true)",String.class,tenant);
        var category=categories.save(new DeviceCategory("Tenant Pump"));var location=locations.save(new FacilityLocation("Tenant Zone",null));
        var pump=equipment.saveAndFlush(new Equipment("TENANT-PUMP","租户水泵",category,location));
        repairs.saveAndFlush(new RepairOrder("TENANT-WO-1",pump,"another-user","tenant-only bearing report",null,OffsetDateTime.now()));
        org.junit.jupiter.api.Assertions.assertEquals(1,repairs.findDiagnosisHistory(pump.getId(),"tenant-admin",true).size());
        MockHttpSession admin=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"tenant-review\",\"employeeNo\":\"tenant-admin\",\"password\":\"Tenant-Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        mvc.perform(post("/api/ai/diagnose").session(admin).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"TENANT-PUMP\",\"description\":\"unmatched quasar failure 9182\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.citations[0].type").value("HISTORY"))
            .andExpect(jsonPath("$.citations[0].excerpt").value(org.hamcrest.Matchers.containsString("TENANT-WO-1")));
    }
    @Test void employeeWithoutEquipmentReadCannotSearchKnowledgeOrUseItAsDiagnosisEvidence()throws Exception{
        var pump=equipment.saveAndFlush(new Equipment("PUMP-EMPLOYEE", "排水泵", categories.save(new DeviceCategory("泵类")), locations.save(new FacilityLocation("Zone D",null))));
        repairs.saveAndFlush(new RepairOrder("R-EMPLOYEE-001",pump,"employee","pump vibration historical report",null,OffsetDateTime.now()));
        MockHttpSession employee=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"employee\",\"password\":\"Employee-Password-2026!\",\"channel\":\"MINI_PROGRAM\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        mvc.perform(get("/api/admin/knowledge").session(employee)).andExpect(status().isForbidden());
        mvc.perform(post("/api/ai/knowledge/ask").session(employee).with(csrf()).contentType("application/json").content("{\"question\":\"pump vibration\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/ai/diagnose").session(employee).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-EMPLOYEE\",\"description\":\"pump vibration\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.citations.length()").value(1)).andExpect(jsonPath("$.citations[0].type").value("HISTORY"));
    }
    @Test void knowledgeArticlesAreFilteredByTheReadersEquipmentDepartmentAndLocationScope()throws Exception{
        mvc.perform(post("/api/public/trial").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"tenant-scoped\",\"enterpriseName\":\"Tenant Scoped\",\"adminEmployeeNo\":\"scope-admin\",\"adminName\":\"Scope Admin\",\"contactEmail\":\"scope@example.test\",\"adminPassword\":\"Scope-Admin-Password-2026!\",\"verificationCode\":\"integration-test-registration-code\"}"))
            .andExpect(status().isCreated());
        String tenant="tenant-scoped";jdbc.queryForObject("select set_config('smartinspect.enterprise_code',?,true)",String.class,tenant);jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);
        Long department=jdbc.queryForObject("INSERT INTO department(enterprise_code,name) VALUES (?,?) RETURNING id",Long.class,tenant,"Scoped Department");
        jdbc.queryForObject("select set_config('smartinspect.location_create','true',true)",String.class);
        Long allowedLocation=jdbc.queryForObject("INSERT INTO facility_location(enterprise_code,name) VALUES (?,?) RETURNING id",Long.class,tenant,"Allowed Area");
        Long deniedLocation=jdbc.queryForObject("INSERT INTO facility_location(enterprise_code,name) VALUES (?,?) RETURNING id",Long.class,tenant,"Denied Area");
        jdbc.queryForObject("select set_config('smartinspect.location_create','false',true)",String.class);
        AppUser reader=users.saveAndFlush(new AppUser(tenant,"scoped-reader","Scoped Reader",encoder.encode("Scoped-Reader-Password-2026!"),Set.of(Role.EMPLOYEE)));
        jdbc.update("UPDATE app_user SET department_id=? WHERE id=?",department,reader.getId());
        Long role=jdbc.queryForObject("INSERT INTO custom_role(enterprise_code,name) VALUES (?,?) RETURNING id",Long.class,tenant,"Scoped Equipment Reader");
        jdbc.update("INSERT INTO custom_role_permission(role_id,permission) VALUES (?,'EQUIPMENT_READ')",role);
        jdbc.update("INSERT INTO custom_role_department(role_id,department_id) VALUES (?,?)",role,department);
        jdbc.update("INSERT INTO custom_role_location(role_id,location_id) VALUES (?,?)",role,allowedLocation);
        jdbc.update("INSERT INTO app_user_custom_role(user_id,role_id) VALUES (?,?)",reader.getId(),role);
        var allowedCategory=categories.saveAndFlush(new DeviceCategory("Allowed Pump"));var deniedCategory=categories.saveAndFlush(new DeviceCategory("Denied Pump"));
        var allowed=equipment.save(new Equipment("SCOPED-ALLOWED","Allowed pump",allowedCategory,locations.findById(allowedLocation).orElseThrow()));allowed.setOwnerEmployeeNo("scoped-reader");
        var denied=equipment.save(new Equipment("SCOPED-DENIED","Denied pump",deniedCategory,locations.findById(deniedLocation).orElseThrow()));denied.setOwnerEmployeeNo("scoped-reader");equipment.flush();
        articles.saveAndFlush(new KnowledgeArticle(tenant,"FAQ",allowedCategory,"Allowed category guide","scope target","allowed evidence","scope-admin"));
        articles.saveAndFlush(new KnowledgeArticle(tenant,"FAQ",deniedCategory,"Denied category guide","scope target","denied evidence","scope-admin"));
        MockHttpSession session=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"tenant-scoped\",\"employeeNo\":\"scoped-reader\",\"password\":\"Scoped-Reader-Password-2026!\",\"channel\":\"MINI_PROGRAM\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        mvc.perform(get("/api/admin/knowledge").session(session).param("q","scope target")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("Allowed category guide"));
        mvc.perform(post("/api/ai/knowledge/ask").session(session).with(csrf()).contentType("application/json").content("{\"question\":\"scope target\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.citations.length()").value(1)).andExpect(jsonPath("$.citations[0].title").value("Allowed category guide"));
    }
    @Test void enterpriseApiCredentialIsReturnedOnceScopeCheckedAndRevocable()throws Exception{
        MockHttpSession admin=(MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        var created=mvc.perform(post("/api/org/api-credentials").session(admin).with(csrf()).contentType("application/json").content("{\"label\":\"readonly integration\",\"scopes\":[\"EQUIPMENT_READ\"]}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.apiKey").isString()).andReturn();
        String apiKey=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.apiKey");
        mvc.perform(get("/api/open/v1/equipment").header("Authorization","Bearer "+apiKey)).andExpect(status().isOk());
        mvc.perform(get("/api/open/v1/repairs").header("Authorization","Bearer "+apiKey)).andExpect(status().isForbidden());
        Number idValue=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");long id=idValue.longValue();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/org/api-credentials/"+id).session(admin).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/open/v1/equipment").header("Authorization","Bearer "+apiKey)).andExpect(status().isUnauthorized());
    }
}
