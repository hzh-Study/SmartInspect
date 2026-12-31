package com.smartinspect.integrations;

import com.smartinspect.catalog.DeviceCategory;
import com.smartinspect.catalog.DeviceCategoryRepository;
import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import com.smartinspect.catalog.FacilityLocation;
import com.smartinspect.catalog.FacilityLocationRepository;
import java.net.URI;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="smartinspect.webhooks.encryption-key=integration-test-webhook-encryption-key")
@Transactional
class WebhookDeliveryTest {
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired WebhookDeliveryService delivery;
    @Autowired WebhookSecretBox secrets;
    @Autowired EquipmentRepository equipment;
    @Autowired DeviceCategoryRepository categories;
    @Autowired FacilityLocationRepository locations;
    @MockitoBean WebhookTransport transport;

    @Test void callbackTransportRejectsIpv6UniqueLocalAndIpv4SharedAddressRanges(){
        var pinnedTransport=new JdkWebhookTransport();
        assertThrows(IllegalArgumentException.class,()->pinnedTransport.send("GENERIC",URI.create("https://[fd00::1]/hook"),"secret","{}",1L));
        assertThrows(IllegalArgumentException.class,()->pinnedTransport.send("GENERIC",URI.create("https://100.64.0.1/hook"),"secret","{}",1L));
    }

    @Test void repairEventsQueueSignedAdapterDeliveryAndTrackSuccess()throws Exception{
        long deliveryId=queueDelivery();when(transport.send(eq("GENERIC"),any(URI.class),eq("test-signing-secret"),contains("COMPLETED"),anyLong())).thenReturn(204);
        delivery.dispatchDue();
        var row=jdbc.queryForMap("SELECT status,attempts,last_http_status,delivered_at FROM webhook_delivery WHERE id=?",deliveryId);
        assertEquals("DELIVERED",row.get("status"));assertEquals(1,row.get("attempts"));assertEquals(204,row.get("last_http_status"));assertNotNull(row.get("delivered_at"));
    }

    @Test void callbackFailuresBackOffThenBecomeManuallyRetryable()throws Exception{
        long id=queueDelivery();when(transport.send(anyString(),any(URI.class),anyString(),anyString(),anyLong())).thenReturn(503);
        for(int attempt=0;attempt<5;attempt++){jdbc.update("UPDATE webhook_delivery SET next_attempt_at=CURRENT_TIMESTAMP WHERE id=?",id);delivery.dispatchDue();}
        var row=jdbc.queryForMap("SELECT status,attempts,last_error FROM webhook_delivery WHERE id=?",id);
        assertEquals("FAILED",row.get("status"));assertEquals(5,row.get("attempts"));assertEquals("HTTP 503",row.get("last_error"));
    }

    private long queueDelivery(){jdbc.queryForObject("select set_config('smartinspect.system','true',true)",String.class);
        var category=categories.save(new DeviceCategory("Test"));var location=locations.save(new FacilityLocation("Test",null));var device=equipment.save(new Equipment("HOOK-DEVICE","Test",category,location));
        String cipher=secrets.encrypt("test-signing-secret");Long subscription=jdbc.queryForObject("INSERT INTO webhook_subscription(label,provider,delivery_url,secret_ciphertext,event_types,created_by) VALUES ('test','GENERIC','https://example.test/hook',?,ARRAY['COMPLETED'],'admin') RETURNING id",Long.class,cipher);
        Long repair=jdbc.queryForObject("INSERT INTO repair_order(ticket_no,equipment_id,reporter_employee_no,description,photo_key,created_at) VALUES ('HOOK-TICKET',?, 'admin','test','',?) RETURNING id",Long.class,device.getId(),OffsetDateTime.now());
        jdbc.update("INSERT INTO repair_event(repair_id,employee_no,event_type,detail,created_at) VALUES (?, 'tech','COMPLETED','test event',?)",repair,OffsetDateTime.now());
        Long id=jdbc.queryForObject("SELECT id FROM webhook_delivery WHERE subscription_id=?",Long.class,subscription);return id;
    }
}
