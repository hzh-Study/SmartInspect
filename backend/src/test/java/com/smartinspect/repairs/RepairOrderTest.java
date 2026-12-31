package com.smartinspect.repairs;

import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
import com.smartinspect.catalog.DeviceCategory;
import com.smartinspect.catalog.DeviceCategoryRepository;
import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import com.smartinspect.catalog.FacilityLocation;
import com.smartinspect.catalog.FacilityLocationRepository;
import com.smartinspect.catalog.InspectionItemRepository;
import com.smartinspect.inspections.InspectionSubmissionRepository;
import com.smartinspect.planning.InspectionPlanRepository;
import com.smartinspect.planning.InspectionTaskRepository;
import com.smartinspect.planning.ScheduleFailureRepository;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import software.amazon.awssdk.services.s3.S3Client;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RepairOrderTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired RepairOrderRepository repairs;
    @Autowired EquipmentRepository equipment;
    @Autowired DeviceCategoryRepository categories;
    @Autowired FacilityLocationRepository locations;
    @Autowired InspectionItemRepository inspectionItems;
    @Autowired InspectionSubmissionRepository submissions;
    @Autowired InspectionTaskRepository tasks;
    @Autowired InspectionPlanRepository plans;
    @Autowired ScheduleFailureRepository failures;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @MockitoBean S3Client s3;
    @BeforeEach void resetData() {
        reset(s3);new org.springframework.transaction.support.TransactionTemplate(transactions).execute(status->{jdbc.queryForObject("select set_config('smartinspect.enterprise_code','default',true)",String.class);jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);repairs.deleteAllInBatch();submissions.deleteAllInBatch();failures.deleteAllInBatch();tasks.deleteAllInBatch();jdbc.update("DELETE FROM plan_equipment");plans.deleteAllInBatch();inspectionItems.deleteAllInBatch();equipment.deleteAllInBatch();categories.deleteAllInBatch();locations.deleteAllInBatch();users.deleteAllInBatch();users.save(new AppUser("inspector","巡检员",encoder.encode("Inspector-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));var category=categories.saveAndFlush(new DeviceCategory("水泵"));var location=locations.saveAndFlush(new FacilityLocation("B2",null));equipment.saveAndFlush(new Equipment("PUMP-001","排水泵",category,location));return null;});
    }
    private Equipment saveEquipment(String categoryName,String locationName,String code,String name){return new org.springframework.transaction.support.TransactionTemplate(transactions).execute(status->{jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);var category=categories.saveAndFlush(new DeviceCategory(categoryName));var location=locations.saveAndFlush(new FacilityLocation(locationName,null));return equipment.saveAndFlush(new Equipment(code,name,category,location));});}
    @Test void employeeExplicitlyReportsAndCanTrackOnlyTheirOwnOrder() throws Exception {
        MockHttpSession inspector = login("inspector", "Inspector-Password-2026!");
        MockMultipartFile photo = new MockMultipartFile("photo", "fault.png", "image/png", new byte[]{1,2,3});
        MvcResult created = mvc.perform(multipart("/api/repairs").file(photo).session(inspector).with(csrf())
                .param("deviceCode", "PUMP-001").param("description", "泵体渗水"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.ticketNo").isString())
            .andExpect(jsonPath("$.deviceCode").value("PUMP-001")).andExpect(jsonPath("$.status").value("NEW")).andReturn();
        String ticket = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.ticketNo");
        mvc.perform(get("/api/repairs/mine").session(inspector)).andExpect(status().isOk()).andExpect(jsonPath("$[0].ticketNo").value(ticket));
        mvc.perform(get("/api/repairs/" + ticket).session(inspector)).andExpect(status().isOk()).andExpect(jsonPath("$.description").value("泵体渗水"));
        verify(s3).putObject(any(software.amazon.awssdk.services.s3.model.PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class));
    }
    @Test void employeeCanSeeOnlyThePublicSummaryOfExistingDeviceOrders() throws Exception {
        MockHttpSession inspector = login("inspector", "Inspector-Password-2026!");
        MockMultipartFile photo = new MockMultipartFile("photo", "fault.png", "image/png", new byte[]{1,2,3});
        mvc.perform(multipart("/api/repairs").file(photo).session(inspector).with(csrf())
                .param("deviceCode", "PUMP-001").param("description", "泵体渗水"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/repairs/open-summary").param("deviceCode", "PUMP-001").session(inspector))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].ticketNo").isString())
            .andExpect(jsonPath("$[0].description").value("泵体渗水"))
            .andExpect(jsonPath("$[0].status").value("NEW"))
            .andExpect(jsonPath("$[0].reporterEmployeeNo").doesNotExist())
            .andExpect(jsonPath("$[0].photoKey").doesNotExist());
    }
    @Test void followingAnExistingOrderMakesItVisibleToFollowerWithoutChangingReporter() throws Exception {
        users.save(new AppUser("worker", "员工", encoder.encode("Worker-Password-2026!"), Set.of(Role.EMPLOYEE)));
        MockHttpSession reporter = login("inspector", "Inspector-Password-2026!");
        MockHttpSession follower = login("worker", "Worker-Password-2026!");
        MockMultipartFile photo = new MockMultipartFile("photo", "fault.png", "image/png", new byte[]{1,2,3});
        MvcResult created = mvc.perform(multipart("/api/repairs").file(photo).session(reporter).with(csrf())
                .param("deviceCode", "PUMP-001").param("description", "泵体渗水"))
            .andExpect(status().isCreated()).andReturn();
        String ticket = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.ticketNo");
        mvc.perform(get("/api/repairs/" + ticket).session(follower)).andExpect(status().isForbidden());
        mvc.perform(post("/api/repairs/" + ticket + "/follow").session(follower).with(csrf()))
            .andExpect(status().isOk());
        mvc.perform(get("/api/repairs/mine").session(follower)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].ticketNo").value(ticket)).andExpect(jsonPath("$[0].relationship").value("FOLLOWING"));
        mvc.perform(get("/api/repairs/mine").session(reporter)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].relationship").value("REPORTED"));
        mvc.perform(get("/api/repairs/" + ticket).session(follower)).andExpect(status().isOk());
    }
    @Test void followerCanAddAnAttributedUpdateWhileUnrelatedEmployeeCannot() throws Exception {
        users.save(new AppUser("worker", "员工", encoder.encode("Worker-Password-2026!"), Set.of(Role.EMPLOYEE)));
        MockHttpSession reporter = login("inspector", "Inspector-Password-2026!");
        MockHttpSession worker = login("worker", "Worker-Password-2026!");
        MockMultipartFile photo = new MockMultipartFile("photo", "fault.png", "image/png", new byte[]{1,2,3});
        MvcResult created = mvc.perform(multipart("/api/repairs").file(photo).session(reporter).with(csrf())
                .param("deviceCode", "PUMP-001").param("description", "泵体渗水"))
            .andExpect(status().isCreated()).andReturn();
        String ticket = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.ticketNo");
        mvc.perform(post("/api/repairs/" + ticket + "/updates").session(worker).with(csrf())
                .contentType("application/json").content("{\"description\":\"水量增加\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/repairs/" + ticket + "/follow").session(worker).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/" + ticket + "/updates").session(worker).with(csrf())
                .contentType("application/json").content("{\"description\":\"水量增加\"}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/repairs/" + ticket + "/updates").session(reporter))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].employeeNo").value("worker"))
            .andExpect(jsonPath("$[0].description").value("水量增加"))
            .andExpect(jsonPath("$[0].createdAt").isString());
    }
    @Test void employeeCanReportADifferentFaultWithoutPhoto() throws Exception {
        MockHttpSession inspector = login("inspector", "Inspector-Password-2026!");
        mvc.perform(post("/api/repairs").session(inspector).with(csrf()).contentType("application/json")
                .content("{\"deviceCode\":\"PUMP-001\",\"description\":\"电机有异响\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.ticketNo").isString())
            .andExpect(jsonPath("$.description").value("电机有异响"));
    }
    @Test void technicianCanAttachPhotoToCompletedRepair() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        users.save(new AppUser("outsider", "其他员工", encoder.encode("Worker-Password-2026!"), Set.of(Role.EMPLOYEE)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!"), tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}"))
            .andExpect(status().isOk());
        MockMultipartFile photo=new MockMultipartFile("photos","repair.png","image/png",new byte[]{1,2,3});
        mvc.perform(multipart("/api/repairs/"+ticket+"/complete").file(photo).session(tech).with(csrf())
                .param("version","2").param("cause","磨损").param("resolution","更换").param("parts","密封圈").param("minutes","30"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_ACCEPTANCE"));
        MvcResult workResult=mvc.perform(get("/api/repairs/"+ticket+"/work").session(reporter))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].technician").value("tech1"))
            .andExpect(jsonPath("$[0].photoCount").value(1)).andReturn();
        Number workId=com.jayway.jsonpath.JsonPath.read(workResult.getResponse().getContentAsString(),"$[0].id");
        when(s3.getObjectAsBytes(any(software.amazon.awssdk.services.s3.model.GetObjectRequest.class))).thenReturn(
            software.amazon.awssdk.core.ResponseBytes.fromByteArray(software.amazon.awssdk.services.s3.model.GetObjectResponse.builder().contentType("image/png").build(),new byte[]{1,2,3}));
        mvc.perform(get("/api/repairs/"+ticket+"/work/"+workId+"/photos/0").session(reporter)).andExpect(status().isOk());
        mvc.perform(get("/api/repairs/"+ticket+"/work/"+workId+"/photos/0").session(login("outsider","Worker-Password-2026!"))).andExpect(status().isForbidden());
        verify(s3).putObject(any(software.amazon.awssdk.services.s3.model.PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class));
    }
    @Test void stagedPhotosCanBeRetriedAndAttachedToOneRepair() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!"), tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}"))
            .andExpect(status().isOk());
        MockMultipartFile photo=new MockMultipartFile("photo","repair.png","image/png",new byte[]{1,2,3});
        mvc.perform(multipart("/api/repairs/"+ticket+"/work-photos").file(photo).session(tech).with(csrf()).param("uploadId","photo-1"))
            .andExpect(status().isOk());
        mvc.perform(multipart("/api/repairs/"+ticket+"/work-photos").file(photo).session(tech).with(csrf()).param("uploadId","photo-1"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json")
                .content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"密封圈\",\"minutes\":30,\"photoIds\":[\"photo-1\"]}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/repairs/"+ticket+"/work").session(reporter)).andExpect(jsonPath("$[0].photoCount").value(1));
        verify(s3).putObject(any(software.amazon.awssdk.services.s3.model.PutObjectRequest.class),any(software.amazon.awssdk.core.sync.RequestBody.class));
    }
    @Test void reporterCanRejectThenApproveWithBothRepairRoundsPreserved() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!"), tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"无\",\"minutes\":30}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/reject").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":3,\"reason\":\"仍然漏水\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":4,\"cause\":\"密封\",\"resolution\":\"重新安装\",\"parts\":\"密封圈\",\"minutes\":20}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/approve").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":5}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(get("/api/repairs/"+ticket+"/work").session(reporter)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/repairs/"+ticket+"/events").session(reporter)).andExpect(jsonPath("$[4].eventType").value("REJECTED"))
            .andExpect(jsonPath("$[4].detail").value("仍然漏水"));
    }
    @Test void equipmentRemainsFaultyUntilAllOpenOrdersFinish() throws Exception {
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!");
        MvcResult first=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"异响\"}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/equipment/lookup").param("code","PUMP-001").session(reporter))
            .andExpect(status().isOk()).andExpect(jsonPath("$.repairStatus").value("FAULT"));
        String ticket=com.jayway.jsonpath.JsonPath.read(first.getResponse().getContentAsString(),"$.ticketNo");
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession admin=login("admin2","Admin-Password-2026!"), tech=login("tech1","Tech-Password-2026!");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/lookup").param("code","PUMP-001").session(reporter)).andExpect(jsonPath("$.repairStatus").value("REPAIRING"));
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"无\",\"minutes\":30}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/approve").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":3}")).andExpect(status().isOk());
        mvc.perform(get("/api/equipment/lookup").param("code","PUMP-001").session(reporter)).andExpect(jsonPath("$.repairStatus").value("FAULT"));
    }
    @Test void adminCanCloseAnIncorrectOrderOnlyWithReason() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"误报\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/close").session(admin).with(csrf()).contentType("application/json").content("{\"version\":0,\"reason\":\"\",\"category\":\"FALSE_ALARM\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/repairs/"+ticket+"/close").session(admin).with(csrf()).contentType("application/json").content("{\"version\":0,\"reason\":\"确认误报\",\"category\":\"FALSE_ALARM\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        mvc.perform(get("/api/equipment/lookup").param("code","PUMP-001").session(reporter)).andExpect(jsonPath("$.repairStatus").value("NORMAL"));
    }
    @Test void uninvolvedAdminCanApproveOnBehalfWithReason() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!"), tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"无\",\"minutes\":30}")).andExpect(status().isOk());
        mvc.perform(post("/api/admin/repairs/"+ticket+"/approve-on-behalf").session(admin).with(csrf()).contentType("application/json").content("{\"version\":3,\"reason\":\"报修人无法联系\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(get("/api/repairs/"+ticket+"/events").session(reporter)).andExpect(jsonPath("$[4].employeeNo").value("admin2"))
            .andExpect(jsonPath("$[4].detail").value("报修人无法联系"));
    }
    @Test void concurrentAssignmentsAllowOnlyOneAdminToWin() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        users.save(new AppUser("tech2", "维修乙", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin1=login("admin2","Admin-Password-2026!"), admin2=login("admin2","Admin-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var start=new java.util.concurrent.CountDownLatch(1);
        try {
            var first=pool.submit(()->{start.await();return mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin1).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andReturn().getResponse().getStatus();});
            var second=pool.submit(()->{start.await();return mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin2).with(csrf()).contentType("application/json").content("{\"technician\":\"tech2\",\"version\":0}")).andReturn().getResponse().getStatus();});
            start.countDown();org.junit.jupiter.api.Assertions.assertEquals(Set.of(200,409),Set.of(first.get(),second.get()));
        } finally { pool.shutdownNow(); }
        mvc.perform(get("/api/repairs/"+ticket+"/events").session(reporter)).andExpect(jsonPath("$.length()").value(2));
    }
    @Test void adminWhoAcceptedWorkCannotApproveThatOrder() throws Exception {
        users.save(new AppUser("admintech", "管理员维修工", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN, Role.TECHNICIAN)));
        users.save(new AppUser("tech2", "维修乙", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admintech","Admin-Password-2026!"), tech=login("tech2","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}")).andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"admintech\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(admin).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech2\",\"version\":2,\"reason\":\"换班\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":3}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":4,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"无\",\"minutes\":30}")).andExpect(status().isOk());
        mvc.perform(post("/api/admin/repairs/"+ticket+"/approve-on-behalf").session(admin).with(csrf()).contentType("application/json").content("{\"version\":5,\"reason\":\"报修人无法联系\"}")).andExpect(status().isForbidden());
    }
    @Test void adminAssignsAndReassignsOnlyCurrentTechnicianCanAccept() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        users.save(new AppUser("tech2", "维修乙", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!"), tech1=login("tech1","Tech-Password-2026!"), tech2=login("tech2","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json")
                .content("{\"technician\":\"tech1\",\"version\":0}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ASSIGNED"));
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json")
                .content("{\"technician\":\"tech2\",\"version\":0,\"reason\":\"并发操作\"}"))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/admin/repairs").session(admin)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].ticketNo").value(ticket));
        mvc.perform(get("/api/repairs/assigned").session(tech1)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].ticketNo").value(ticket));
        mvc.perform(get("/api/repairs/assigned").session(tech2)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech1).with(csrf()).contentType("application/json").content("{\"version\":1}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json")
                .content("{\"technician\":\"tech2\",\"version\":2,\"reason\":\"换班\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ASSIGNED"));
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech1).with(csrf()).contentType("application/json").content("{\"version\":3}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech2).with(csrf()).contentType("application/json").content("{\"version\":3}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech1).with(csrf()).contentType("application/json")
                .content("{\"version\":4,\"cause\":\"密封老化\",\"resolution\":\"更换\",\"parts\":\"密封圈\",\"minutes\":30}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech2).with(csrf()).contentType("application/json")
                .content("{\"version\":4,\"cause\":\"密封老化\",\"resolution\":\"更换\",\"parts\":\"密封圈\",\"minutes\":30}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_ACCEPTANCE"));
        mvc.perform(get("/api/repairs/"+ticket+"/events").session(reporter)).andExpect(status().isOk())
            .andExpect(jsonPath("$[1].eventType").value("ASSIGNED"))
            .andExpect(jsonPath("$[5].eventType").value("COMPLETED"));
    }
    @Test void rejectedOrderCanBeReassignedAfterOriginalTechnicianDisabled() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        users.save(new AppUser("tech1", "维修甲", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        users.save(new AppUser("tech2", "维修乙", encoder.encode("Tech-Password-2026!"), Set.of(Role.EMPLOYEE, Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!"), tech1=login("tech1","Tech-Password-2026!"), tech2=login("tech2","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}")).andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech1).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech1).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"密封\",\"resolution\":\"更换\",\"parts\":\"圈\",\"minutes\":30}")).andExpect(status().isOk());
        mvc.perform(post("/api/admin/accounts/tech1/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"离职\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/reject").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":3,\"reason\":\"仍漏水\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech2\",\"version\":4,\"reason\":\"原维修人已离职\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech2).with(csrf()).contentType("application/json").content("{\"version\":5}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech2).with(csrf()).contentType("application/json").content("{\"version\":6,\"cause\":\"再次检查\",\"resolution\":\"更换\",\"parts\":\"圈\",\"minutes\":20}")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_ACCEPTANCE"));
    }

    @Test void administratorCanSetPriorityAndDeadlines() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/service-targets").session(admin).with(csrf()).contentType("application/json")
                .content("{\"version\":0,\"priority\":\"HIGH\",\"responseDueAt\":\"2030-01-01T01:00:00+08:00\",\"completionDueAt\":\"2030-01-02T01:00:00+08:00\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.priority").value("HIGH"))
            .andExpect(jsonPath("$.responseDueAt").exists()).andExpect(jsonPath("$.completionDueAt").exists());
        mvc.perform(get("/api/admin/repairs").param("priority","HIGH").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/admin/repairs").param("priority","LOW").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
    @Test void overdueTargetsAreVisibleOnDispatchList() throws Exception {
        users.save(new AppUser("admin2", "管理员", encoder.encode("Admin-Password-2026!"), Set.of(Role.EMPLOYEE, Role.ADMIN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"), admin=login("admin2","Admin-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}"))
            .andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/service-targets").session(admin).with(csrf()).contentType("application/json")
                .content("{\"version\":0,\"priority\":\"HIGH\",\"responseDueAt\":\"2020-01-01T00:00:00Z\",\"completionDueAt\":\"2020-01-02T00:00:00Z\"}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/admin/repairs").session(admin)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].responseOverdue").value(true)).andExpect(jsonPath("$[0].completionOverdue").value(true));
    }
    @Test void reporterCanRateCompletedRepairOnce() throws Exception {
        users.save(new AppUser("admin2","管理员",encoder.encode("Admin-Password-2026!"),Set.of(Role.EMPLOYEE,Role.ADMIN)));
        users.save(new AppUser("tech1","维修工",encoder.encode("Tech-Password-2026!"),Set.of(Role.EMPLOYEE,Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"),admin=login("admin2","Admin-Password-2026!"),tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}")).andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"无\",\"minutes\":30}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/approve").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":3}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/rating").session(tech).with(csrf()).contentType("application/json").content("{\"version\":4,\"score\":5,\"comment\":\"满意\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/repairs/"+ticket+"/rating").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":4,\"score\":5,\"comment\":\"满意\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.score").value(5));
        mvc.perform(post("/api/repairs/"+ticket+"/rating").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":5,\"score\":4,\"comment\":\"重复\"}")).andExpect(status().isConflict());
    }
    @Test void completedRepairCanCreateLinkedRework() throws Exception {
        users.save(new AppUser("admin2","管理员",encoder.encode("Admin-Password-2026!"),Set.of(Role.EMPLOYEE,Role.ADMIN)));
        users.save(new AppUser("tech1","维修工",encoder.encode("Tech-Password-2026!"),Set.of(Role.EMPLOYEE,Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"),admin=login("admin2","Admin-Password-2026!"),tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}")).andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"无\",\"minutes\":30}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/approve").session(reporter).with(csrf()).contentType("application/json").content("{\"version\":3}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/rework").session(reporter).with(csrf()).contentType("application/json").content("{\"description\":\"再次漏水\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("NEW")).andExpect(jsonPath("$.originalTicketNo").value(ticket));
    }
    @Test void repairWorkStoresStructuredPartsAndConsumables() throws Exception {
        users.save(new AppUser("admin2","管理员",encoder.encode("Admin-Password-2026!"),Set.of(Role.EMPLOYEE,Role.ADMIN)));
        users.save(new AppUser("tech1","维修工",encoder.encode("Tech-Password-2026!"),Set.of(Role.EMPLOYEE,Role.TECHNICIAN)));
        MockHttpSession reporter=login("inspector","Inspector-Password-2026!"),admin=login("admin2","Admin-Password-2026!"),tech=login("tech1","Tech-Password-2026!");
        MvcResult created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-001\",\"description\":\"漏水\"}")).andExpect(status().isCreated()).andReturn();
        String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
        mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"tech1\",\"version\":0}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
        mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"磨损\",\"resolution\":\"更换\",\"parts\":\"密封圈\",\"minutes\":30,\"materials\":[{\"kind\":\"PART\",\"name\":\"密封圈\",\"quantity\":2,\"unit\":\"个\"},{\"kind\":\"CONSUMABLE\",\"name\":\"润滑油\",\"quantity\":1,\"unit\":\"瓶\"}]}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/repairs/"+ticket+"/work").session(reporter)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].materials.length()").value(2)).andExpect(jsonPath("$[0].materials[0].name").value("密封圈"));
    }
    private MockHttpSession login(String employeeNo, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"" + employeeNo + "\",\"password\":\"" + password + "\",\"channel\":\"MOBILE\"}"))
            .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
