package com.smartinspect.repairs;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service public class RepairHandoverService {
 private final RepairOrderRepository repairs; private final RepairEventRepository events;
 RepairHandoverService(RepairOrderRepository repairs,RepairEventRepository events){this.repairs=repairs;this.events=events;}
 @Transactional public int handover(String oldEmployee,String replacement,String actor,String reason){int count=0;for(RepairOrder r:repairs.findByTechnicianEmployeeNoOrderByCreatedAtDesc(oldEmployee)){if(List.of("ASSIGNED","IN_PROGRESS").contains(r.getStatus())){r.assign(replacement);events.save(new RepairEvent(r,actor,"ASSIGNED",replacement+" "+reason));count++;}}return count;}
}
