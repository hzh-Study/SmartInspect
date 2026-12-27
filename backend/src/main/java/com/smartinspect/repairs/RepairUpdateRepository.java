package com.smartinspect.repairs;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RepairUpdateRepository extends JpaRepository<RepairUpdate,Long> {
 List<RepairUpdate> findByRepairIdOrderByCreatedAtAsc(Long repairId);
}
