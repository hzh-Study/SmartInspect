package com.smartinspect.catalog;

import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
import java.util.Set;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.transaction.annotation.Transactional
class CatalogManagementTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired InspectionItemRepository inspectionItems;
    @Autowired EquipmentRepository equipment;
    @Autowired DeviceCategoryRepository categories;
    @Autowired FacilityLocationRepository locations;
    @Autowired com.smartinspect.planning.InspectionPlanRepository plans;
    @Autowired com.smartinspect.planning.InspectionTaskRepository tasks;
    @Autowired com.smartinspect.planning.ScheduleFailureRepository failures;
    @Autowired com.smartinspect.inspections.InspectionSubmissionRepository submissions;
    @Autowired com.smartinspect.repairs.RepairOrderRepository repairs;
    @BeforeEach void resetUsers() {
        jdbc.queryForObject("select set_config('smartinspect.system', 'true', true)", String.class);
        repairs.deleteAll();
        submissions.deleteAll();
        failures.deleteAll();
        tasks.deleteAll();
        plans.deleteAll();
        inspectionItems.deleteAll();
        equipment.deleteAll();
        categories.deleteAll();
        locations.deleteAll();
        users.deleteAll();
        users.flush();
        users.save(new AppUser("admin", "Demo Admin", encoder.encode("Initial-Admin-Password!"), Set.of(Role.ADMIN)));
        users.save(new AppUser("inspector", "巡检员", encoder.encode("Inspector-Password-2026!"), Set.of(Role.EMPLOYEE, Role.INSPECTOR)));
    }

    @Test
    void adminCreatesCatalogAndInspectorCanLookUpDeviceCard() throws Exception {
        MockHttpSession admin = login("admin", "Initial-Admin-Password!", "ADMIN");
        MvcResult category = mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"排水泵\"}"))
                .andExpect(status().isCreated()).andReturn();
        Number categoryId = com.jayway.jsonpath.JsonPath.read(category.getResponse().getContentAsString(), "$.id");
        MvcResult location = mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"地下车库 B2\"}"))
                .andExpect(status().isCreated()).andReturn();
        Number locationId = com.jayway.jsonpath.JsonPath.read(location.getResponse().getContentAsString(), "$.id");
        MvcResult device = mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json")
                .content("{\"code\":\"PUMP-001\",\"name\":\"B2 排水泵\",\"categoryId\":" + categoryId + ",\"locationId\":" + locationId + ",\"ownerEmployeeNo\":\"inspector\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.ownerEmployeeNo").value("inspector")).andReturn();
        Number equipmentId = com.jayway.jsonpath.JsonPath.read(device.getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/admin/equipment/" + equipmentId + "/inspection-items").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"运行声音\",\"standard\":\"无异响\",\"sortOrder\":1}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json")
                .content("{\"code\":\"PUMP-001\",\"name\":\"重复编号\",\"categoryId\":" + categoryId + ",\"locationId\":" + locationId + ",\"ownerEmployeeNo\":\"inspector\"}"))
            .andExpect(status().isConflict());

        MockHttpSession inspector = login("inspector", "Inspector-Password-2026!", "MOBILE");
        mvc.perform(get("/api/equipment/lookup").session(inspector).param("code", "PUMP-001"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("B2 排水泵"))
            .andExpect(jsonPath("$.category").value("排水泵"))
            .andExpect(jsonPath("$.location").value("地下车库 B2"))
            .andExpect(jsonPath("$.inspectionItems[0].standard").value("无异响"));
    }

    @Test
    void disableEnableAndArchiveEquipmentPreserveTasksAndOpenRepairs() throws Exception {
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN");
        MvcResult category=mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"停用分类\"}")).andExpect(status().isCreated()).andReturn();
        Number categoryId=com.jayway.jsonpath.JsonPath.read(category.getResponse().getContentAsString(),"$.id");
        MvcResult location=mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"停用位置\"}")).andExpect(status().isCreated()).andReturn();
        Number locationId=com.jayway.jsonpath.JsonPath.read(location.getResponse().getContentAsString(),"$.id");
        MvcResult created=mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json")
                .content("{\"code\":\"PUMP-T14\",\"name\":\"停用泵\",\"categoryId\":"+categoryId+",\"locationId\":"+locationId+",\"ownerEmployeeNo\":\"inspector\"}"))
            .andExpect(status().isCreated()).andReturn();
        Number equipmentId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
        mvc.perform(post("/api/admin/equipment/"+equipmentId+"/inspection-items").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"声音\",\"standard\":\"无异响\",\"sortOrder\":1}"))
            .andExpect(status().isCreated());

        String today=java.time.LocalDate.now().toString();
        MvcResult planResult=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"停用计划\",\"frequency\":\"DAILY\",\"weekdays\":[1,2,3,4,5,6,7],\"validFrom\":\""+today+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+equipmentId+"]}"))
            .andExpect(status().isCreated()).andReturn();
        Number planId=com.jayway.jsonpath.JsonPath.read(planResult.getResponse().getContentAsString(),"$.id");
        mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+today+"&throughDate="+today).session(admin).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
        MvcResult todayTask=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk()).andReturn();
        Number taskId=com.jayway.jsonpath.JsonPath.read(todayTask.getResponse().getContentAsString(),"$[0].id");

        var plan=plans.findById(((Number)planId).longValue()).orElseThrow();
        var device=equipment.findById(((Number)equipmentId).longValue()).orElseThrow();
        var overdue=tasks.save(new com.smartinspect.planning.InspectionTask(plan,device,java.time.LocalDate.now().minusDays(1)));
        var openRepair=repairs.save(new com.smartinspect.repairs.RepairOrder("WO-T14-OPEN-2",device,"inspector","停用前工单",null,java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"))));

        mvc.perform(get("/api/admin/equipment/"+equipmentId+"/disable-impact").session(admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.futureTasks.length()").value(1))
            .andExpect(jsonPath("$.overdueTasks.length()").value(1))
            .andExpect(jsonPath("$.openRepairTickets.length()").value(1));
        mvc.perform(post("/api/admin/equipment/"+equipmentId+"/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"计划报废\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DISABLED"));
        mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("CANCELLED"));
        org.assertj.core.api.Assertions.assertThat(tasks.findById(overdue.getId()).orElseThrow().getStatus()).isEqualTo("PENDING");
        mvc.perform(get("/api/equipment/lookup").session(inspector).param("code","PUMP-T14")).andExpect(status().isNotFound());
        mvc.perform(post("/api/repairs").session(inspector).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-T14\",\"description\":\"停用后报修\"}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
                .content("{\"name\":\"停用后计划\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+equipmentId+"]}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/equipment/"+equipmentId+"/archive").session(admin).with(csrf())).andExpect(status().isConflict());

        mvc.perform(post("/api/admin/equipment/"+equipmentId+"/enable").session(admin).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ENABLED"));
        String tomorrow=java.time.LocalDate.now().plusDays(1).toString();
        mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+tomorrow+"&throughDate="+tomorrow).session(admin).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        openRepair.close(); repairs.save(openRepair);
        mvc.perform(post("/api/admin/equipment/"+equipmentId+"/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"归档前停用\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/admin/equipment/"+equipmentId+"/archive").session(admin).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        org.assertj.core.api.Assertions.assertThat(repairs.findByTicketNo("WO-T14-OPEN-2").orElseThrow().getStatus()).isEqualTo("CLOSED");
    }

    @Test
    void adminStatsExposeCountsAndDrillDownDetails() throws Exception {
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN");
        MvcResult category=mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"统计分类\"}")).andExpect(status().isCreated()).andReturn();
        Number categoryId=com.jayway.jsonpath.JsonPath.read(category.getResponse().getContentAsString(),"$.id");
        MvcResult location=mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"统计位置\"}")).andExpect(status().isCreated()).andReturn();
        Number locationId=com.jayway.jsonpath.JsonPath.read(location.getResponse().getContentAsString(),"$.id");
        mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json").content("{\"code\":\"STAT-001\",\"name\":\"统计设备\",\"categoryId\":"+categoryId+",\"locationId\":"+locationId+",\"ownerEmployeeNo\":\"inspector\"}")).andExpect(status().isCreated());
        mvc.perform(get("/api/admin/stats").session(admin)).andExpect(status().isOk())
            .andExpect(jsonPath("$.equipmentTotal").value(1))
            .andExpect(jsonPath("$.normal").value(1))
            .andExpect(jsonPath("$.fault").value(0))
            .andExpect(jsonPath("$.repairing").value(0))
            .andExpect(jsonPath("$.disabled").value(0))
            .andExpect(jsonPath("$.overdueDetails").isArray())
            .andExpect(jsonPath("$.pendingAcceptanceDetails").isArray());
    }

    @Test
    void demoSeedIsIdempotentAndResetRequiresConfirmation() throws Exception {
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN");
        mvc.perform(post("/api/admin/demo/seed").session(admin).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.equipment").value("DEMO-PUMP-001"));
        mvc.perform(post("/api/admin/demo/seed").session(admin).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/admin/demo/reset").session(admin).with(csrf()).contentType("application/json").content("{\"confirm\":\"wrong\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/demo/reset").session(admin).with(csrf()).contentType("application/json").content("{\"confirm\":\"RESET_SMARTINSPECT_DEMO\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.reset").value(true));
        mvc.perform(get("/api/admin/equipment").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void equipmentSearchLabelAndSafeDeletePathsWork() throws Exception {
        MockHttpSession admin=login("admin","Initial-Admin-Password!","ADMIN");
        MvcResult category=mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"检索分类\"}")).andExpect(status().isCreated()).andReturn();
        Number categoryId=com.jayway.jsonpath.JsonPath.read(category.getResponse().getContentAsString(),"$.id");
        MvcResult location=mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"检索园区\"}")).andExpect(status().isCreated()).andReturn();
        Number locationId=com.jayway.jsonpath.JsonPath.read(location.getResponse().getContentAsString(),"$.id");
        MvcResult child=mvc.perform(post("/api/admin/locations").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"检索楼层\",\"parentId\":"+locationId+"}")).andExpect(status().isCreated()).andReturn();
        Number childId=com.jayway.jsonpath.JsonPath.read(child.getResponse().getContentAsString(),"$.id");
        MvcResult device=mvc.perform(post("/api/admin/equipment").session(admin).with(csrf()).contentType("application/json").content("{\"code\":\"SEARCH-001\",\"name\":\"检索泵\",\"categoryId\":"+categoryId+",\"locationId\":"+childId+",\"ownerEmployeeNo\":\"inspector\"}")).andExpect(status().isCreated()).andReturn();
        Number equipmentId=com.jayway.jsonpath.JsonPath.read(device.getResponse().getContentAsString(),"$.id");
        mvc.perform(get("/api/admin/equipment/search").param("q","SEARCH").param("locationId",locationId.toString()).session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/admin/equipment/"+equipmentId+"/label").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.qrPayload").value("SMARTINSPECT:SEARCH-001"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/categories/"+categoryId).session(admin).with(csrf())).andExpect(status().isConflict());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/locations/"+locationId).session(admin).with(csrf())).andExpect(status().isConflict());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/locations/"+childId).session(admin).with(csrf())).andExpect(status().isConflict());
        MvcResult emptyCategory=mvc.perform(post("/api/admin/categories").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"空分类\"}")).andExpect(status().isCreated()).andReturn();
        Number emptyId=com.jayway.jsonpath.JsonPath.read(emptyCategory.getResponse().getContentAsString(),"$.id");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/categories/"+emptyId).session(admin).with(csrf())).andExpect(status().isOk());
    }

    private MockHttpSession login(String employeeNo, String password, String channel) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"" + employeeNo + "\",\"password\":\"" + password + "\",\"channel\":\"" + channel + "\"}"))
            .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}






