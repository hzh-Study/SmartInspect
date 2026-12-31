package com.smartinspect.catalog;

import com.smartinspect.auth.*;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class EquipmentAttachmentTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc; @Autowired AppUserRepository users; @Autowired PasswordEncoder encoder;
 @Autowired DeviceCategoryRepository categories; @Autowired FacilityLocationRepository locations; @Autowired EquipmentRepository equipment;
 @MockitoBean S3Client s3;
 @Test void administratorCanStoreAndReadManual() throws Exception {
  jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);
  users.save(new AppUser("attachment-admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.EMPLOYEE,Role.ADMIN)));users.flush();
  DeviceCategory category=categories.save(new DeviceCategory("Manual category"));FacilityLocation location=locations.save(new FacilityLocation("Manual location",null));
  Equipment device=equipment.save(new Equipment("MANUAL-001","Pump",category,location));
  var login=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"attachment-admin\",\"password\":\"Admin-Password-2026!\",\"channel\":\"ADMIN\"}")).andExpect(status().isOk()).andReturn();
  MockHttpSession admin=(MockHttpSession)login.getRequest().getSession(false);
  MockMultipartFile file=new MockMultipartFile("file","manual.pdf","application/pdf",new byte[]{1,2,3});
  var uploaded=mvc.perform(multipart("/api/admin/equipment/"+device.getId()+"/attachments").file(file).param("kind","MANUAL").session(admin).with(csrf()))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("manual.pdf")).andReturn();
  Number id=com.jayway.jsonpath.JsonPath.read(uploaded.getResponse().getContentAsString(),"$.id");
  when(s3.getObjectAsBytes(any(software.amazon.awssdk.services.s3.model.GetObjectRequest.class))).thenReturn(software.amazon.awssdk.core.ResponseBytes.fromByteArray(software.amazon.awssdk.services.s3.model.GetObjectResponse.builder().contentType("application/pdf").build(),new byte[]{1,2,3}));
  mvc.perform(get("/api/admin/equipment/"+device.getId()+"/attachments/"+id).session(admin)).andExpect(status().isOk()).andExpect(content().bytes(new byte[]{1,2,3}));
 }
}
