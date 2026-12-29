package com.smartinspect.planning;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ScheduleFailureRepository extends JpaRepository<ScheduleFailure,Long> {
 List<ScheduleFailure> findByPlanIdAndExecuteDateAndResolvedFalse(Long planId,LocalDate executeDate);
 List<ScheduleFailure> findByResolvedFalseOrderByExecuteDateAsc();
 boolean existsByPlanIdAndEquipmentIdAndExecuteDateAndResolvedFalse(Long planId,Long equipmentId,LocalDate date);
}
