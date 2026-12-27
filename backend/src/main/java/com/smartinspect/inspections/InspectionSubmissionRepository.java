package com.smartinspect.inspections;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface InspectionSubmissionRepository extends JpaRepository<InspectionSubmission,Long> {
 Optional<InspectionSubmission> findByTaskId(Long taskId);
 Optional<InspectionSubmission> findByEmployeeNoAndClientSubmissionId(String employeeNo,String clientSubmissionId);
 @Query("select distinct s from InspectionSubmission s join fetch s.items join fetch s.task t join fetch t.equipment e where e.code = :code order by s.submittedAt desc")
 java.util.List<InspectionSubmission> historyByEquipmentCode(@Param("code") String code);
}
