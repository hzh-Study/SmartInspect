package com.smartinspect.planning;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface InspectionTaskRepository extends JpaRepository<InspectionTask,Long> {
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @Query("select t from InspectionTask t where t.id=:id")
 java.util.Optional<InspectionTask> findForUpdate(@Param("id") Long id);
 boolean existsByPlanIdAndEquipmentIdAndExecuteDate(Long planId,Long equipmentId,LocalDate executeDate);
 List<InspectionTask> findByAssigneeEmployeeNoAndExecuteDateOrderByWindowStart(String employeeNo,LocalDate executeDate);
 List<InspectionTask> findAllByOrderByExecuteDateAscWindowStartAsc();
 boolean existsByAssigneeEmployeeNoAndStatusIn(String employee,java.util.List<String> statuses);
 java.util.List<InspectionTask> findByAssigneeEmployeeNoAndStatusIn(String employee,java.util.List<String> statuses);
 java.util.List<InspectionTask> findByEquipmentIdAndStatusIn(Long equipmentId,java.util.List<String> statuses);
}

