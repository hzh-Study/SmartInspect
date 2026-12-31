package com.smartinspect.repairs;

import com.smartinspect.auth.*;
import com.smartinspect.catalog.*;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class RepairMaterialScopeTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc; @Autowired AppUserRepository users; @Autowired PasswordEncoder encoder;
 @Autowired DeviceCategoryRepository categories; @Autowired FacilityLocationRepository locations; @Autowired EquipmentRepository equipment;
 @MockitoBean S3Client s3;
 private MockHttpSession login(String employee,String password)throws Exception{
  var result=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\""+employee+"\",\"password\":\""+password+"\",\"channel\":\"MOBILE\"}")).andExpect(status().isOk()).andReturn();
  return (MockHttpSession)result.getRequest().getSession(false);
 }
 @Test void technicianCanSaveMaterialAndReporterCanReadItWithRowSecurity()throws Exception{
  jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);
  users.save(new AppUser("scope-reporter","Reporter",encoder.encode("Reporter-Password-2026!"),Set.of(Role.EMPLOYEE,Role.INSPECTOR)));
  users.save(new AppUser("scope-tech","Technician",encoder.encode("Tech-Password-2026!"),Set.of(Role.EMPLOYEE,Role.TECHNICIAN)));
  users.save(new AppUser("scope-admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.EMPLOYEE,Role.ADMIN)));
  users.flush();
  DeviceCategory category=categories.save(new DeviceCategory("Material scope")); FacilityLocation location=locations.save(new FacilityLocation("Material scope",null));
  Long deviceId=equipment.save(new Equipment("SCOPE-MATERIAL","Pump",category,location)).getId();
  MockHttpSession reporter=login("scope-reporter","Reporter-Password-2026!"),tech=login("scope-tech","Tech-Password-2026!"),admin=login("scope-admin","Admin-Password-2026!");
  var created=mvc.perform(post("/api/repairs").session(reporter).with(csrf()).contentType("application/json").content("{\"deviceCode\":\"SCOPE-MATERIAL\",\"description\":\"Leak\"}")).andExpect(status().isCreated()).andReturn();
  String ticket=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.ticketNo");
  mvc.perform(post("/api/admin/repairs/"+ticket+"/assign").session(admin).with(csrf()).contentType("application/json").content("{\"technician\":\"scope-tech\",\"version\":0}")).andExpect(status().isOk());
  mvc.perform(post("/api/repairs/"+ticket+"/accept").session(tech).with(csrf()).contentType("application/json").content("{\"version\":1}")).andExpect(status().isOk());
  mvc.perform(get("/api/admin/equipment/"+deviceId+"/status-history").session(admin)).andExpect(status().isOk())
   .andExpect(jsonPath("$[0].newStatus").value("REPAIRING")).andExpect(jsonPath("$[1].newStatus").value("FAULT"));
  mvc.perform(post("/api/repairs/"+ticket+"/complete").session(tech).with(csrf()).contentType("application/json").content("{\"version\":2,\"cause\":\"Wear\",\"resolution\":\"Replace\",\"parts\":\"Seal\",\"minutes\":30,\"materials\":[{\"kind\":\"PART\",\"name\":\"Seal\",\"quantity\":1,\"unit\":\"pc\"}]}"))
   .andExpect(status().isOk());
  mvc.perform(get("/api/repairs/"+ticket+"/work").session(reporter)).andExpect(status().isOk()).andExpect(jsonPath("$[0].materials[0].name").value("Seal"));
 }
}
