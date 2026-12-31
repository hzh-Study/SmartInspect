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
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties="smartinspect.wechat.templates.repair-assigned=test-assigned-template")
@AutoConfigureMockMvc
@Transactional
class WechatNotificationDispatcherTest {
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired WechatNotificationDispatcher dispatcher;
    @Autowired RepairDeadlineNotifier deadlines;
    @Autowired EquipmentRepository equipment;
    @Autowired DeviceCategoryRepository categories;
    @Autowired FacilityLocationRepository locations;
    @Autowired RepairOrderRepository repairs;
    @MockitoBean WechatSubscriptionClient client;

    @BeforeEach void setup(){jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);jdbc.queryForObject("select set_config('smartinspect.enterprise_code','default',true)",String.class);jdbc.queryForObject("select set_config('smartinspect.employee_no','admin',true)",String.class);jdbc.update("DELETE FROM notification_outbox WHERE employee_no='notify-test'");jdbc.update("DELETE FROM message_subscription WHERE employee_no='notify-test'");users.deleteAll();users.flush();AppUser user=users.saveAndFlush(new AppUser("notify-test","Notify Test",encoder.encode("Notify-Test-Password-2026!"),Set.of(Role.ADMIN)));jdbc.update("UPDATE app_user SET wechat_openid='openid-test' WHERE id=?",user.getId());}

    @Test void sendsOnlyConsentedOutboxMessageAndConsumesOneTimeConsent(){
        jdbc.update("INSERT INTO message_subscription(employee_no,event_type,consented) VALUES ('notify-test','REPAIR_ASSIGNED',true)");
        jdbc.update("INSERT INTO notification_outbox(employee_no,event_type,ticket_no,message) VALUES ('notify-test','REPAIR_ASSIGNED','WO-NOTIFY','维修工单已派发')");
        when(client.configured()).thenReturn(true);
        dispatcher.dispatchDue();
        verify(client).sendSubscription("openid-test","test-assigned-template","WO-NOTIFY","维修工单已派发");
        assertEquals("SENT",jdbc.queryForObject("SELECT delivery_state FROM notification_outbox WHERE employee_no='notify-test'",String.class));
        assertFalse(jdbc.queryForObject("SELECT consented FROM message_subscription WHERE employee_no='notify-test'",Boolean.class));
    }

    @Test void bindsExchangedMiniProgramIdentityToAuthenticatedUser()throws Exception{
        when(client.exchangeOpenId("test-mini-code")).thenReturn("openid-from-code");
        var login=mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"enterpriseCode\":\"default\",\"employeeNo\":\"notify-test\",\"password\":\"Notify-Test-Password-2026!\",\"channel\":\"MINI_PROGRAM\"}"))
            .andExpect(status().isOk()).andReturn();MockHttpSession session=(MockHttpSession)login.getRequest().getSession(false);
        mvc.perform(post("/api/notifications/wechat/identity").session(session).with(csrf()).contentType("application/json").content("{\"code\":\"test-mini-code\"}"))
            .andExpect(status().isNoContent());
        assertEquals("openid-from-code",jdbc.queryForObject("SELECT wechat_openid FROM app_user WHERE enterprise_code='default' AND employee_no='notify-test'",String.class));
    }

    @Test void overdueRepairTargetsCreateOneIdempotentSubscriptionEvent(){
        var pump=equipment.save(new Equipment("OVERDUE-NOTIFY","Pump",categories.save(new DeviceCategory("Pump")),locations.save(new FacilityLocation("Zone",null))));pump.setOwnerEmployeeNo("notify-test");equipment.flush();
        RepairOrder repair=new RepairOrder("WO-OVERDUE-NOTIFY",pump,"notify-test","overdue response",null,java.time.OffsetDateTime.now());repair.setServiceTargets("HIGH",java.time.OffsetDateTime.now().minusHours(1),null);repairs.saveAndFlush(repair);
        deadlines.enqueueDue();deadlines.enqueueDue();
        assertEquals(1,jdbc.queryForObject("SELECT count(*) FROM notification_outbox WHERE ticket_no='WO-OVERDUE-NOTIFY' AND event_type='REPAIR_OVERDUE' AND event_key IS NOT NULL",Integer.class));
    }
}
