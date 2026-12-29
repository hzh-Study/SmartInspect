package com.smartinspect.inspections;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
interface SubmissionItemRepository extends JpaRepository<InspectionSubmissionItem,Long>{
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @Query("select i from InspectionSubmissionItem i where i.taskItemSnapshotId=:id") Optional<InspectionSubmissionItem> findForUpdate(@Param("id") Long id);
 List<InspectionSubmissionItem> findByDecision(String decision);
 List<InspectionSubmissionItem> findByDecisionAndSubmissionEmployeeNo(String decision,String employeeNo);
}
