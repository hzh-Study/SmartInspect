package com.smartinspect.repairs;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
interface RepairEventRepository extends JpaRepository<RepairEvent,Long>{List<RepairEvent> findByRepairIdOrderByCreatedAtAsc(Long id);boolean existsByRepairIdAndEmployeeNoAndEventType(Long id,String employeeNo,String eventType);}
