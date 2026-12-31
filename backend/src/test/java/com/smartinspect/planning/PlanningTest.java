package com.smartinspect.planning;

import com.smartinspect.auth.*;
import com.smartinspect.catalog.*;
import java.time.LocalDate;
import java.time.LocalTime;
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

@SpringBootTest @AutoConfigureMockMvc @org.springframework.transaction.annotation.Transactional
class PlanningTest {
 @Autowired MockMvc mvc; @Autowired AppUserRepository users; @Autowired PasswordEncoder encoder;
 @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
 @Autowired com.smartinspect.inspections.InspectionSubmissionRepository submissions; @Autowired InspectionItemRepository items; @Autowired EquipmentRepository equipment; @Autowired InspectionPlanRepository plans; @Autowired InspectionTaskRepository tasks; @Autowired ScheduleFailureRepository failures; @Autowired ScheduleRunner runner; @Autowired DeviceCategoryRepository categories; @Autowired FacilityLocationRepository locations;
 @Autowired com.smartinspect.repairs.RepairOrderRepository repairs;
 @BeforeEach void reset(){jdbc.queryForObject("select set_config('smartinspect.system', 'true', true)",String.class);repairs.deleteAll();submissions.deleteAll();failures.deleteAll();tasks.deleteAll();plans.deleteAll();items.deleteAll();equipment.deleteAll();categories.deleteAll();locations.deleteAll();users.deleteAll();users.flush();users.save(new AppUser("admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.ADMIN)));users.save(new AppUser("inspector","Inspector",encoder.encode("Inspector-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));}
 @Test void publishCreatesAssignedTasksWithStandardsSnapshotAndDeduplicates() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Pump")); FacilityLocation location=locations.save(new FacilityLocation("B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-PLAN-01","Pump 1",category,location)); items.save(new InspectionItem(device,"Noise","No unusual noise",1));
  String today=LocalDate.now().toString();
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
      .content("{\"name\":\"Daily pump\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:59\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
    .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
      .content("{\"name\":\"Conflicting pump\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"windowStart\":\"09:00:00\",\"windowEnd\":\"10:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
    .andExpect(status().isCreated());
  mvc.perform(get("/api/admin/plans/"+planId+"/preview").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.taskCount").value(14)).andExpect(jsonPath("$.conflicts.length()").value(org.hamcrest.Matchers.greaterThan(0)));
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").session(admin).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.created").value(14));
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").session(admin).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.created").value(0));
  mvc.perform(get("/api/admin/tasks").param("date",today).param("employeeNo","inspector").param("location","B2").param("status","PENDING").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today)).andExpect(status().isOk())
    .andExpect(jsonPath("$[0].equipmentCode").value("PUMP-PLAN-01"))
    .andExpect(jsonPath("$[0].items[0].standard").value("No unusual noise"));
 }
 @Test void missedScheduleIsLabeledAndRetryableAndCancelableBeforeDeadline() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Pump")); FacilityLocation location=locations.save(new FacilityLocation("B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-RETRY-01","Pump retry",category,location)); items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate today=LocalDate.now().plusDays(1), yesterday=today.minusDays(2);
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
      .content("{\"name\":\"Retry plan\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+yesterday+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
    .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  device.disable(); equipment.save(device);
  mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+yesterday+"&throughDate="+yesterday).session(admin).with(csrf()))
    .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(0)).andExpect(jsonPath("$.failures.length()").value(1));
  device.enable(); equipment.save(device);
  mvc.perform(post("/api/admin/plans/"+planId+"/retry?date="+yesterday).session(admin).with(csrf()))
    .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
  MockHttpSession inspector=login("inspector","Inspector-Password-2026!","MOBILE");
  mvc.perform(get("/api/tasks/mine").session(inspector).param("date",yesterday.toString()))
    .andExpect(status().isOk()).andExpect(jsonPath("$[0].systemDelayed").value(true));
  mvc.perform(post("/api/admin/plans/"+planId+"/publish?fromDate="+today+"&throughDate="+today).session(admin).with(csrf())).andExpect(status().isOk());
  MvcResult todayTask=mvc.perform(get("/api/tasks/mine").session(inspector).param("date",today.toString())).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(todayTask.getResponse().getContentAsString(),"$[0].id");
  mvc.perform(post("/api/admin/tasks/"+taskId+"/cancel").session(admin).with(csrf()).contentType("application/json").content("{\"reason\":\"设备临时施工\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.canceledBy").value("admin"));
 } @Test void recoveryMarksSameDayAfterDeadlineAsSystemDelayed() throws Exception {
  DeviceCategory category=categories.save(new DeviceCategory("Recovery Pump"));FacilityLocation location=locations.save(new FacilityLocation("Recovery B2",null));Equipment device=equipment.save(new Equipment("PUMP-RECOVERY","Recovery pump",category,location));items.save(new InspectionItem(device,"Noise","Quiet",1));
  String today=LocalDate.now().toString();InspectionPlan plan=plans.save(new InspectionPlan("Recovery plan","DAILY","1,2,3,4,5,6,7",LocalDate.now(),null,LocalTime.of(0,0),LocalTime.of(0,0),"inspector"));plan.addDevice(device);plans.save(plan);
  runner.recoverMissedDates();
  var generated=tasks.findAll().stream().filter(t->t.getEquipment().getId().equals(device.getId())).findFirst().orElseThrow();
  org.junit.jupiter.api.Assertions.assertEquals("SYSTEM_DELAY",generated.getStatus());
 }
 @Test void partialPlanUpdateKeepsExistingEndDate() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Update Pump"));FacilityLocation location=locations.save(new FacilityLocation("Update B2",null));Equipment device=equipment.save(new Equipment("PUMP-UPDATE","Update pump",category,location));items.save(new InspectionItem(device,"Noise","Quiet",1));
  String today=LocalDate.now().toString(),tomorrow=LocalDate.now().plusDays(1).toString();
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"原始计划\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+today+"\",\"validTo\":\""+tomorrow+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"12:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}")).andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/admin/plans/"+planId).session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"改名计划\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("改名计划"));
  org.junit.jupiter.api.Assertions.assertEquals(tomorrow,plans.findById(planId.longValue()).orElseThrow().getValidTo().toString());
 }
 @Test void intervalPlanPublishesOnlyEverySecondDay() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Interval Pump"));
  FacilityLocation location=locations.save(new FacilityLocation("Interval B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-INTERVAL","Interval pump",category,location));
  items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate start=LocalDate.now().plusDays(1);
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
      .content("{\"name\":\"Every two days\",\"frequency\":\"INTERVAL_DAYS\",\"interval\":2,\"weekdays\":[1],\"validFrom\":\""+start+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"12:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
      .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").param("fromDate",start.toString()).param("throughDate",start.plusDays(4).toString()).session(admin).with(csrf()))
      .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(3));
  mvc.perform(get("/api/admin/tasks").param("date",start.plusDays(1).toString()).session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
 }
 @Test void intervalWeekPlanUsesCalendarWeeksAndSelectedWeekdays() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Weekly Pump"));
  FacilityLocation location=locations.save(new FacilityLocation("Weekly B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-INTERVAL-WEEK","Weekly pump",category,location));
  items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate start=LocalDate.now().plusDays(1).with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.WEDNESDAY));
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
      .content("{\"name\":\"Every two weeks\",\"frequency\":\"INTERVAL_WEEKS\",\"interval\":2,\"weekdays\":[1],\"validFrom\":\""+start+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"12:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
      .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  LocalDate nextMonday=start.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").param("fromDate",start.toString()).param("throughDate",nextMonday.plusWeeks(1).toString()).session(admin).with(csrf()))
      .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
  mvc.perform(get("/api/admin/tasks").param("date",nextMonday.toString()).session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/api/admin/tasks").param("date",nextMonday.plusWeeks(1).toString()).session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
 }
 @Test void editingIntervalPlanChangesFutureSchedule() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Editable interval"));
  FacilityLocation location=locations.save(new FacilityLocation("Editable B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-EDIT-INTERVAL","Pump",category,location));
  items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate start=LocalDate.now().plusDays(1);
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json")
      .content("{\"name\":\"Interval\",\"frequency\":\"INTERVAL_DAYS\",\"interval\":2,\"weekdays\":[1],\"validFrom\":\""+start+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"12:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
      .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/admin/plans/"+planId).session(admin).with(csrf()).contentType("application/json").content("{\"interval\":3}"))
      .andExpect(status().isOk()).andExpect(jsonPath("$.interval").value(3));
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").param("fromDate",start.toString()).param("throughDate",start.plusDays(6).toString()).session(admin).with(csrf()))
      .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(3));
 }
 @Test void transferredTaskAppearsOnlyForNewInspector() throws Exception {
  users.save(new AppUser("inspector2","Inspector 2",encoder.encode("Inspector-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Transfer Pump")); FacilityLocation location=locations.save(new FacilityLocation("Transfer B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-TRANSFER","Pump",category,location));items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate date=LocalDate.now().plusDays(1);
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Transfer\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+date+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"12:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
      .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").param("fromDate",date.toString()).param("throughDate",date.toString()).session(admin).with(csrf())).andExpect(status().isOk());
  MvcResult list=mvc.perform(get("/api/admin/tasks").param("date",date.toString()).session(admin)).andExpect(status().isOk()).andReturn();
  Number taskId=com.jayway.jsonpath.JsonPath.read(list.getResponse().getContentAsString(),"$[0].id");
  mvc.perform(post("/api/admin/tasks/"+taskId+"/transfer").session(admin).with(csrf()).contentType("application/json").content("{\"employeeNo\":\"inspector2\",\"reason\":\"人员调整\"}"))
      .andExpect(status().isOk()).andExpect(jsonPath("$.assigneeEmployeeNo").value("inspector2"));
  mvc.perform(get("/api/tasks/mine").param("date",date.toString()).session(login("inspector","Inspector-Password-2026!","MOBILE"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/api/tasks/mine").param("date",date.toString()).session(login("inspector2","Inspector-Password-2026!","MOBILE"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
 }
 @Test void overdueEscalationExcludesRecentlyMissedTasks() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Reminder Pump"));FacilityLocation location=locations.save(new FacilityLocation("Reminder B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-REMINDER","Pump",category,location));items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate start=LocalDate.now().minusDays(2);
  MvcResult created=mvc.perform(post("/api/admin/plans").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Reminders\",\"frequency\":\"DAILY\",\"weekdays\":[1],\"validFrom\":\""+start+"\",\"windowStart\":\"00:00:00\",\"windowEnd\":\"23:59:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
      .andExpect(status().isCreated()).andReturn();
  Number planId=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
  mvc.perform(post("/api/admin/plans/"+planId+"/publish").param("fromDate",start.toString()).param("throughDate",start.plusDays(1).toString()).session(admin).with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/admin/tasks/overdue").param("escalated","true").session(admin)).andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].executeDate").value(start.toString()));
 }
 @Test void administratorCreatesOneOffInspectionTask() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory category=categories.save(new DeviceCategory("Ad hoc Pump"));FacilityLocation location=locations.save(new FacilityLocation("Ad hoc B2",null));
  Equipment device=equipment.save(new Equipment("PUMP-ADHOC","Pump",category,location));items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate date=LocalDate.now().plusDays(1);
  mvc.perform(post("/api/admin/tasks/extra").session(admin).with(csrf()).contentType("application/json").content("{\"name\":\"Extra inspection\",\"date\":\""+date+"\",\"windowStart\":\"08:00:00\",\"windowEnd\":\"12:00:00\",\"assigneeEmployeeNo\":\"inspector\",\"equipmentIds\":["+device.getId()+"]}"))
      .andExpect(status().isCreated()).andExpect(jsonPath("$.created").value(1));
  mvc.perform(get("/api/tasks/mine").param("date",date.toString()).session(login("inspector","Inspector-Password-2026!","MOBILE")))
      .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].equipmentCode").value("PUMP-ADHOC"));
 }
 private MockHttpSession login(String no,String password,String channel)throws Exception{MvcResult r=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\""+no+"\",\"password\":\""+password+"\",\"channel\":\""+channel+"\"}" )).andExpect(status().isOk()).andReturn();return (MockHttpSession)r.getRequest().getSession(false);}
}



