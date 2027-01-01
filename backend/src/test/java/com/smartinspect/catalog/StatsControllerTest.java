package com.smartinspect.catalog;

import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
import com.smartinspect.planning.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @AutoConfigureMockMvc @org.springframework.transaction.annotation.Transactional
class StatsControllerTest {
 @Autowired MockMvc mvc; @Autowired AppUserRepository users; @Autowired PasswordEncoder encoder; @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
 @Autowired DeviceCategoryRepository categories; @Autowired FacilityLocationRepository locations; @Autowired EquipmentRepository equipment; @Autowired InspectionItemRepository items; @Autowired InspectionPlanRepository plans; @Autowired InspectionTaskRepository tasks; @Autowired com.smartinspect.repairs.RepairOrderRepository repairs;
 @BeforeEach void reset(){jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);repairs.deleteAll();tasks.deleteAll();plans.deleteAll();items.deleteAll();equipment.deleteAll();categories.deleteAll();locations.deleteAll();users.deleteAll();users.flush();users.save(new AppUser("admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.ADMIN)));users.save(new AppUser("inspector","Inspector",encoder.encode("Inspector-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));}
 @Test void monthlyStatsMatchAcceptanceRatios() throws Exception {
  MockHttpSession admin=login("admin","Admin-Password-2026!","ADMIN");
  DeviceCategory cat=categories.save(new DeviceCategory("Stats Pump"));FacilityLocation loc=locations.save(new FacilityLocation("Stats B2",null));Equipment device=equipment.save(new Equipment("STATS-001","Stats pump",cat,loc));items.save(new InspectionItem(device,"Noise","Quiet",1));
  LocalDate start=LocalDate.now().minusMonths(1).withDayOfMonth(1); InspectionPlan plan=plans.save(new InspectionPlan("Stats plan","DAILY","1,2,3,4,5,6,7",start,null,LocalTime.of(8,0),LocalTime.of(23,59),"inspector"));plan.addDevice(device);plans.save(plan);
  for(int day=1;day<=8;day++){InspectionTask t=new InspectionTask(plan,device,start.withDayOfMonth(day));t.addItem("Noise","Quiet",1);t.complete(false,null);tasks.save(t);}
  InspectionTask late=new InspectionTask(plan,device,start.withDayOfMonth(9));late.addItem("Noise","Quiet",1);late.complete(true,"补交");tasks.save(late);
  InspectionTask pending=new InspectionTask(plan,device,start.withDayOfMonth(10));pending.addItem("Noise","Quiet",1);tasks.save(pending);
  InspectionTask cancelled=new InspectionTask(plan,device,start.withDayOfMonth(11));cancelled.addItem("Noise","Quiet",1);cancelled.cancel("演示","admin");tasks.save(cancelled);
  InspectionTask delayed=new InspectionTask(plan,device,start.withDayOfMonth(12));delayed.addItem("Noise","Quiet",1);delayed.markSystemDelayed();tasks.save(delayed);
  InspectionTask future=new InspectionTask(plan,device,start.plusMonths(1).withDayOfMonth(1));future.addItem("Noise","Quiet",1);tasks.save(future);
  var repairCreatedAt=start.plusDays(1).atStartOfDay(java.time.ZoneId.of("Asia/Shanghai")).toOffsetDateTime();
  com.smartinspect.repairs.RepairOrder assigned=new com.smartinspect.repairs.RepairOrder("STATS-R-001",device,"admin","noise",null,repairCreatedAt);assigned.assign("inspector");repairs.save(assigned);
  com.smartinspect.repairs.RepairOrder active=new com.smartinspect.repairs.RepairOrder("STATS-R-002",device,"admin","vibration",null,repairCreatedAt);active.assign("inspector");active.accept();repairs.save(active);
  mvc.perform(get("/api/admin/stats").param("from",start.toString()).param("to",start.withDayOfMonth(start.lengthOfMonth()).toString()).session(admin)).andExpect(status().isOk())
   .andExpect(jsonPath("$.dueTasks").value(10)).andExpect(jsonPath("$.onTimeTasks").value(8)).andExpect(jsonPath("$.lateTasks").value(1)).andExpect(jsonPath("$.missedTasks").value(2)).andExpect(jsonPath("$.notSubmittedTasks").value(1))
   .andExpect(jsonPath("$.completionRate").value(90.0)).andExpect(jsonPath("$.onTimeRate").value(80.0)).andExpect(jsonPath("$.missedRate").value(20.0)).andExpect(jsonPath("$.systemDelayedTasks").value(1))
   .andExpect(jsonPath("$.faultRate").value(100.0)).andExpect(jsonPath("$.technicianWorkloads[0].employeeNo").value("inspector"))
   .andExpect(jsonPath("$.technicianWorkloads[0].assignedRepairs").value(2)).andExpect(jsonPath("$.technicianWorkloads[0].activeRepairs").value(2));
  mvc.perform(get("/api/admin/stats/export").param("from",start.toString()).param("to",start.withDayOfMonth(start.lengthOfMonth()).toString()).session(admin))
   .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Disposition",org.hamcrest.Matchers.containsString("smartinspect-report-")))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentTypeCompatibleWith("text/csv"))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("巡检完成率")))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("故障设备率")))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("人员工单数 - inspector")))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("90.0%")));
 }
 private MockHttpSession login(String no,String password,String channel)throws Exception{var r=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\""+no+"\",\"password\":\""+password+"\",\"channel\":\""+channel+"\"}")).andExpect(status().isOk()).andReturn();return (MockHttpSession)r.getRequest().getSession(false);}
}
