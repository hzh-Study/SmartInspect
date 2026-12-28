package com.smartinspect.inspections;

import com.smartinspect.auth.*;
import com.smartinspect.catalog.*;
import com.smartinspect.planning.*;
import java.time.LocalDate;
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
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @AutoConfigureMockMvc
class InspectionSubmissionTest {
 @Autowired MockMvc mvc; @Autowired AppUserRepository users; @Autowired PasswordEncoder encoder;
 @Autowired InspectionSubmissionRepository submissions; @Autowired ScheduleFailureRepository failures; @Autowired InspectionTaskRepository tasks; @Autowired InspectionPlanRepository plans;
 @org.springframework.test.context.bean.override.mockito.MockitoSpyBean com.smartinspect.repairs.RepairOrderRepository repairs;
 @org.springframework.test.context.bean.override.mockito.MockitoBean software.amazon.awssdk.services.s3.S3Client s3;
 @Autowired com.smartinspect.catalog.InspectionItemRepository items; @Autowired EquipmentRepository equipment; @Autowired DeviceCategoryRepository categories; @Autowired FacilityLocationRepository locations;
 @BeforeEach void reset(){org.mockito.Mockito.reset(repairs);repairs.deleteAll();submissions.deleteAll();failures.deleteAll();tasks.deleteAll();plans.deleteAll();items.deleteAll();equipment.deleteAll();categories.deleteAll();locations.deleteAll();users.deleteAll();users.save(new AppUser("admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.ADMIN)));users.save(new AppUser("inspector","Inspector",encoder.encode("Inspector-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));}
 @Test void inspectorSubmitsEveryNormalItemAndCanReviewEquipmentHistory() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Pump"));FacilityLocation loc=locations.save(new FacilityLocation("B2",null));Equipment device=equipment.save(new Equipment("PUMP-RESULT-01","Pump result",cat,loc));items.save(new InspectionItem(device,"Noise","No unusual noise",1));
  String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Submission test\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}" )).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").session(admin).with(csrf())).andExpect(status().isOk());
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  MvcResult taskResult=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].id");
  Number itemId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].items[0].id");
  String body="{\"verifiedDeviceCode\":\"PUMP-RESULT-01\",\"verificationMethod\":\"SCAN\",\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"NORMAL\"}]}";
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.items[0].outcome").value("NORMAL"));
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body)).andExpect(status().isConflict());
  mvc.perform(get("/api/equipment/PUMP-RESULT-01/history").session(inspector)).andExpect(status().isOk())
    .andExpect(jsonPath("$[0].items[0].name").value("Noise"));
  users.save(new AppUser("employee","Employee",encoder.encode("Employee-Password-2026!"),Set.of(Role.EMPLOYEE)));
  MockHttpSession employee=login("employee","Employee-Password-2026!","MOBILE");
  mvc.perform(get("/api/equipment/PUMP-RESULT-01/history").session(employee)).andExpect(status().isForbidden());
 }
 @Test void overdueTaskNeedsReasonAndRetainsMissedMarkerAfterMakeup() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Pump"));FacilityLocation loc=locations.save(new FacilityLocation("B2",null));Equipment device=equipment.save(new Equipment("PUMP-LATE-01","Pump late",cat,loc));items.save(new InspectionItem(device,"Pressure","Within range",1));
  LocalDate yesterday=LocalDate.now().minusDays(1);
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Late test\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+yesterday+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"17:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}" )).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+yesterday+"&throughDate="+yesterday).session(admin).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
  mvc.perform(get("/api/admin/tasks/overdue").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$[0].overdue").value(true));
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  MvcResult taskResult=mvc.perform(get("/api/tasks/mine/overdue").session(inspector)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].id");
  Number itemId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].items[0].id");
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content("{\"verifiedDeviceCode\":\"PUMP-LATE-01\",\"verificationMethod\":\"SCAN\",\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"NORMAL\"}]}" )).andExpect(status().isBadRequest());
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content("{\"verifiedDeviceCode\":\"PUMP-LATE-01\",\"verificationMethod\":\"SCAN\",\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"NORMAL\"}],\"lateReason\":\"地下车库断网后补交\"}" )).andExpect(status().isCreated());
  mvc.perform(get("/api/admin/tasks").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$[0].wasMissed").value(true)).andExpect(jsonPath("$[0].lateSubmission").value(true)).andExpect(jsonPath("$[0].lateReason").value("地下车库断网后补交"));
  mvc.perform(get("/api/admin/tasks/overdue").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
 }
 @Test void abnormalItemRequiresExplicitDecisionAndDeferralDoesNotCreateRepair() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Pump"));FacilityLocation loc=locations.save(new FacilityLocation("B2",null));Equipment device=equipment.save(new Equipment("PUMP-ABNORMAL","Pump",cat,loc));items.save(new InspectionItem(device,"Noise","Normal",1));
  String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Abnormal\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:59\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");mvc.perform(post("/api/admin/plans/"+planId+"/publish").session(admin).with(csrf())).andExpect(status().isOk());
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  MvcResult result=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].id"),itemId=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].items[0].id");
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content("{\"verifiedDeviceCode\":\"WRONG\",\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"ABNORMAL\",\"description\":\"异响\",\"decision\":\"DEFER\",\"decisionReason\":\"继续观察\"}]}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content("{\"verifiedDeviceCode\":\"PUMP-ABNORMAL\",\"verificationMethod\":\"SCAN\",\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"ABNORMAL\",\"description\":\"异响\"}]}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content("{\"verifiedDeviceCode\":\"PUMP-ABNORMAL\",\"verificationMethod\":\"SCAN\",\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"ABNORMAL\",\"description\":\"异响\",\"decision\":\"DEFER\",\"decisionReason\":\"继续观察\"}]}")).andExpect(status().isCreated()).andExpect(jsonPath("$.items[0].decision").value("DEFER"));
  org.junit.jupiter.api.Assertions.assertEquals(0,repairs.count());
  mvc.perform(get("/api/admin/inspections/deferred").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$[0].decisionReason").value("继续观察"));
  mvc.perform(post("/api/inspections/items/"+itemId+"/follow-up").session(inspector).with(csrf()).contentType("application/json").content("{\"decision\":\"REPORT\"}"))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.ticketNo").isString());
  mvc.perform(get("/api/equipment/PUMP-ABNORMAL/history").session(inspector)).andExpect(jsonPath("$[0].items[0].decision").value("DEFER"))
    .andExpect(jsonPath("$[0].items[0].decisionReason").value("继续观察"));
  org.junit.jupiter.api.Assertions.assertEquals(1,repairs.count());
 }
 @Test void groupedAbnormalItemsCreateOnlyOneOrderAtomically() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Pump"));FacilityLocation loc=locations.save(new FacilityLocation("B2",null));Equipment device=equipment.save(new Equipment("PUMP-GROUP","Pump",cat,loc));items.save(new InspectionItem(device,"Noise","Normal",1));items.save(new InspectionItem(device,"Leak","None",2));items.save(new InspectionItem(device,"Pressure","Normal",3));
  String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Group\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:59\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");mvc.perform(post("/api/admin/plans/"+planId+"/publish").session(admin).with(csrf())).andExpect(status().isOk());
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  MvcResult result=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].id"),a=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].items[0].id"),b=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].items[1].id"),c=com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(),"$[0].items[2].id");
  MvcResult existing=mvc.perform(post("/api/repairs").session(inspector).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"PUMP-GROUP\",\"description\":\"压力异常\"}")).andExpect(status().isCreated()).andReturn();
  String existingTicket=com.jayway.jsonpath.JsonPath.read(existing.getResponse().getContentAsString(),"$.ticketNo");
  String body="{\"verifiedDeviceCode\":\"PUMP-GROUP\",\"verificationMethod\":\"SCAN\",\"items\":[{\"itemId\":"+a+",\"outcome\":\"ABNORMAL\",\"description\":\"异响\",\"decision\":\"REPORT\",\"repairGroup\":\"fault-1\"},{\"itemId\":"+b+",\"outcome\":\"ABNORMAL\",\"description\":\"漏水\",\"decision\":\"REPORT\",\"repairGroup\":\"fault-1\"},{\"itemId\":"+c+",\"outcome\":\"ABNORMAL\",\"description\":\"压力偏低\",\"decision\":\"LINK\",\"ticketNo\":\""+existingTicket+"\"}]}";
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body.replace(existingTicket,"WO-UNKNOWN"))).andExpect(status().isConflict());
  org.junit.jupiter.api.Assertions.assertEquals(1,repairs.count());
  mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(jsonPath("$[0].status").value("PENDING"));
  org.mockito.Mockito.doThrow(new org.springframework.dao.DataIntegrityViolationException("simulated repair write failure")).when(repairs).save(org.mockito.ArgumentMatchers.any(com.smartinspect.repairs.RepairOrder.class));
  org.junit.jupiter.api.Assertions.assertThrows(Exception.class,()->mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body)).andReturn());
  org.mockito.Mockito.reset(repairs);
  org.junit.jupiter.api.Assertions.assertEquals(1,repairs.count());
  mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(jsonPath("$[0].status").value("PENDING"));
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body)).andExpect(status().isCreated())
    .andExpect(jsonPath("$.items[0].ticketNo").isString()).andExpect(jsonPath("$.items[1].ticketNo").isString()).andExpect(jsonPath("$.items[2].ticketNo").value(existingTicket));
  org.junit.jupiter.api.Assertions.assertEquals(2,repairs.count());
 }
 @Test void inspectorWorkMustBeHandedOverBeforeDisable() throws Exception {
  users.save(new AppUser("replacement","Replacement",encoder.encode("Replacement-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN"),replacement=login("replacement","Replacement-Password-2026!","MOBILE");
  DeviceCategory cat=categories.save(new DeviceCategory("Pump"));FacilityLocation loc=locations.save(new FacilityLocation("B2",null));Equipment device=equipment.save(new Equipment("PUMP-HANDOVER","Pump",cat,loc));items.save(new InspectionItem(device,"Noise","Normal",1));String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Handover\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:59\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");mvc.perform(post("/api/admin/plans/"+planId+"/publish").session(admin).with(csrf())).andExpect(status().isOk());
  mvc.perform(post("/api/admin/accounts/inspector/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"离职\"}")).andExpect(status().isConflict());
  mvc.perform(post("/api/admin/accounts/inspector/handover").session(admin).with(csrf()).contentType("application/json").content("{\"inspector\":\"replacement\",\"reason\":\"离职交接\"}")).andExpect(status().isOk());
  mvc.perform(post("/api/admin/accounts/inspector/disable").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"离职\"}")).andExpect(status().isOk());
  mvc.perform(get("/api/tasks/mine").session(replacement).param("date",today)).andExpect(jsonPath("$.length()").value(1));
 } @Test void preloadReturnsTasksDevicesAndOpenRepairsForOfflineUse() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Preload Pump"));FacilityLocation loc=locations.save(new FacilityLocation("Preload B2",null));Equipment device=equipment.save(new Equipment("PUMP-PRELOAD","Preload pump",cat,loc));items.save(new InspectionItem(device,"Noise","Quiet",1));
  String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Preload\",\"frequency\":\"DAILY\",\"weekdays\":[1,2,3,4,5,6,7],\"validFrom\":\""+today+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+today+"&throughDate="+today).session(admin).with(csrf())).andExpect(status().isOk());
  repairs.save(new com.smartinspect.repairs.RepairOrder("WO-PRELOAD-OPEN",device,"inspector","离线摘要",null,java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"))));
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  mvc.perform(get("/api/inspections/preload").session(inspector)).andExpect(status().isOk())
   .andExpect(jsonPath("$.tasks.length()").value(1))
   .andExpect(jsonPath("$.devices[0].code").value("PUMP-PRELOAD"))
   .andExpect(jsonPath("$.devices[0].inspectionItems[0].name").value("Noise"))
   .andExpect(jsonPath("$.repairs[0].ticketNo").value("WO-PRELOAD-OPEN"))
   .andExpect(jsonPath("$.fetchedAt").isString());
 }
 @Test void offlineRetryReturnsSameReceiptAndAttachesStagedPhotoOnce() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Retry Pump"));FacilityLocation loc=locations.save(new FacilityLocation("Retry B2",null));Equipment device=equipment.save(new Equipment("PUMP-IDEMPOTENT","Retry pump",cat,loc));items.save(new InspectionItem(device,"Noise","Quiet",1));
  String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Retry\",\"frequency\":\"DAILY\",\"weekdays\":[1,2,3,4,5,6,7],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+today+"&throughDate="+today).session(admin).with(csrf())).andExpect(status().isOk());
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  MvcResult taskResult=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].id");
  Number itemId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].items[0].id");
  MockMultipartFile photo=new MockMultipartFile("photo","offline.png","image/png",new byte[]{1,2,3,4});
  mvc.perform(multipart("/api/tasks/"+taskId+"/photos").file(photo).session(inspector).with(csrf()).param("uploadId","offline-photo-1")).andExpect(status().isOk()).andExpect(jsonPath("$.uploadId").value("offline-photo-1"));
  mvc.perform(multipart("/api/tasks/"+taskId+"/photos").file(photo).session(inspector).with(csrf()).param("uploadId","offline-photo-1")).andExpect(status().isOk());
  String body="{\"verifiedDeviceCode\":\"PUMP-IDEMPOTENT\",\"verificationMethod\":\"SCAN\",\"clientSubmissionId\":\"client-retry-1\",\"photoIds\":[\"offline-photo-1\"],\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"NORMAL\"}]}";
  MvcResult first=mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body)).andExpect(status().isCreated()).andReturn();
  Number firstId=com.jayway.jsonpath.JsonPath.read(first.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(firstId));
  org.junit.jupiter.api.Assertions.assertEquals(1,submissions.count());
  org.junit.jupiter.api.Assertions.assertEquals(1,submissions.findByTaskId(taskId.longValue()).orElseThrow().getItems().size());
 }
 @Test void syncConflictShowsNewRepairAndRequiresExplicitConfirmation() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Conflict Pump"));FacilityLocation loc=locations.save(new FacilityLocation("Conflict B2",null));Equipment device=equipment.save(new Equipment("PUMP-CONFLICT","Conflict pump",cat,loc));items.save(new InspectionItem(device,"Noise","Quiet",1));
  String today=LocalDate.now().toString();
  MvcResult plan=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Conflict\",\"frequency\":\"DAILY\",\"weekdays\":[1,2,3,4,5,6,7],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(plan.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+today+"&throughDate="+today).session(admin).with(csrf())).andExpect(status().isOk());
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  MvcResult taskResult=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].id");
  Number itemId=com.jayway.jsonpath.JsonPath.read(taskResult.getResponse().getContentAsString(),"$[0].items[0].id");
  repairs.save(new com.smartinspect.repairs.RepairOrder("WO-CONFLICT-NEW",device,"inspector","同步期间新增",null,java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"))));
  String body="{\"verifiedDeviceCode\":\"PUMP-CONFLICT\",\"verificationMethod\":\"SCAN\",\"clientSubmissionId\":\"client-conflict-1\",\"offlineSync\":true,\"items\":[{\"itemId\":"+itemId+",\"outcome\":\"ABNORMAL\",\"description\":\"异响\",\"decision\":\"REPORT\",\"repairGroup\":\"fault\"}]}";
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body)).andExpect(status().isConflict());
  mvc.perform(post("/api/tasks/"+taskId+"/submit").session(inspector).with(csrf()).contentType("application/json").content(body.replace("\"clientSubmissionId\":\"client-confilt-1\"","\"clientSubmissionId\":\"client-conflict-2\"").replace("\"offlineSync\":true","\"offlineSync\":true,\"confirmNewRepair\":true"))).andExpect(status().isCreated());
  org.junit.jupiter.api.Assertions.assertEquals(2,repairs.count());
 }
 private MockHttpSession login(String no,String password,String channel)throws Exception{MvcResult r=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\""+no+"\",\"password\":\""+password+"\",\"channel\":\""+channel+"\"}" )).andExpect(status().isOk()).andReturn();return (MockHttpSession)r.getRequest().getSession(false);}
}

