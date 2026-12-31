package com.smartinspect.ai;

import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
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
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @org.springframework.transaction.annotation.Transactional
class AiVisionTest {
    @Autowired MockMvc mvc;@Autowired AppUserRepository users;@Autowired PasswordEncoder encoder;@Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @MockitoBean S3Client s3;@MockitoBean AiTextProvider provider;
    private final byte[] png=new byte[]{(byte)137,80,78,71,13,10,26,10,1,2,3};
    @BeforeEach void setup(){jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);users.deleteAll();users.flush();users.save(new AppUser("admin","Admin",encoder.encode("Admin-Password-2026!"),Set.of(Role.ADMIN)));when(provider.visionConfigured()).thenReturn(false);when(s3.putObject(any(PutObjectRequest.class),any(software.amazon.awssdk.core.sync.RequestBody.class))).thenReturn(PutObjectResponse.builder().build());}
    @Test void originalPhotoStaysPrivateAndReviewerCanConfirmEditedObservation()throws Exception{
        var login=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn();MockHttpSession session=(MockHttpSession)login.getRequest().getSession(false);
        MockMultipartFile image=new MockMultipartFile("image","meter.png","image/png",png);
        var created=mvc.perform(multipart("/api/ai/vision").file(image).param("requestId","vision-001").param("question","读仪表").session(session).with(csrf()))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.modelResult").value(org.hamcrest.Matchers.nullValue())).andExpect(jsonPath("$.originalUrl").value(org.hamcrest.Matchers.containsString("/original"))).andReturn();
        Number id=com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(),"$.id");
        when(s3.getObjectAsBytes(any(software.amazon.awssdk.services.s3.model.GetObjectRequest.class))).thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().contentType("image/png").build(),png));
        mvc.perform(get("/api/ai/vision/"+id+"/original").session(session)).andExpect(status().isOk()).andExpect(content().bytes(png));
        mvc.perform(post("/api/ai/vision/"+id+"/review").session(session).with(csrf()).contentType("application/json").content("{\"decision\":\"CONFIRMED\",\"observations\":\"人工核对：表盘约 1.2\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.reviewState").value("CONFIRMED")).andExpect(jsonPath("$.confirmedObservations").value("人工核对：表盘约 1.2"));
        mvc.perform(multipart("/api/ai/vision").file(image).param("requestId","vision-001").param("question","读仪表").session(session).with(csrf()))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(id.intValue()));verify(s3,times(1)).putObject(any(PutObjectRequest.class),any(software.amazon.awssdk.core.sync.RequestBody.class));
    }
    @Test void failedVisionRequestCanRetryTheSameImageAndRequestIdWithoutDoubleCharging()throws Exception{
        when(provider.visionConfigured()).thenReturn(true);when(provider.visionModel()).thenReturn("test-vision-model");
        when(provider.inspectImage(any(byte[].class),eq("image/png"),eq("读仪表")))
            .thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"temporary failure"))
            .thenReturn("人工核对前的仪表读数候选");
        var login=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"admin\",\"password\":\"Admin-Password-2026!\",\"channel\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andReturn();MockHttpSession session=(MockHttpSession)login.getRequest().getSession(false);
        long previous=jdbc.queryForObject("SELECT COALESCE(sum(units),0) FROM ai_usage_event WHERE enterprise_code='default'",Long.class);
        String requestId="vision-retry-"+java.util.UUID.randomUUID();
        MockMultipartFile image=new MockMultipartFile("image","meter.png","image/png",png);
        mvc.perform(multipart("/api/ai/vision").file(image).param("requestId",requestId).param("question","读仪表").session(session).with(csrf()))
            .andExpect(status().isServiceUnavailable());
        mvc.perform(multipart("/api/ai/vision").file(image).param("requestId",requestId).param("question","读仪表").session(session).with(csrf()))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.modelResult").value("人工核对前的仪表读数候选"));
        verify(provider,times(2)).inspectImage(any(byte[].class),eq("image/png"),eq("读仪表"));
        verify(s3,times(1)).putObject(any(PutObjectRequest.class),any(software.amazon.awssdk.core.sync.RequestBody.class));
        org.junit.jupiter.api.Assertions.assertEquals(previous+1,jdbc.queryForObject("SELECT COALESCE(sum(units),0) FROM ai_usage_event WHERE enterprise_code='default'",Long.class));
    }
}
