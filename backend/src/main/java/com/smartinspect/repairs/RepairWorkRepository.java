package com.smartinspect.repairs;
import org.springframework.data.jpa.repository.JpaRepository;
interface RepairWorkRepository extends JpaRepository<RepairWork,Long>{java.util.List<RepairWork> findByRepairIdOrderByCompletedAtAsc(Long id);boolean existsByRepairIdAndTechnician(Long id,String technician);}
