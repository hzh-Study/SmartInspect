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
 @Query(value="""
   SELECT ((execute_date-:fromDate)/7) AS bucket_index,
          COUNT(*) AS due_count,
          COUNT(*) FILTER (WHERE status='COMPLETED' AND NOT was_missed) AS on_time_count,
          COUNT(*) FILTER (WHERE status='COMPLETED' AND late_submission) AS late_count
   FROM inspection_task
   WHERE execute_date>=:fromDate AND execute_date<=:toDate
     AND status NOT IN ('CANCELLED','SYSTEM_DELAY')
     AND ((execute_date+window_end) AT TIME ZONE 'Asia/Shanghai')<=:cutoff
   GROUP BY bucket_index ORDER BY bucket_index
   """,nativeQuery=true)
 java.util.List<Object[]> aggregateWeeklyDueStats(@Param("fromDate")LocalDate fromDate,@Param("toDate")LocalDate toDate,@Param("cutoff")java.time.OffsetDateTime cutoff);
}

