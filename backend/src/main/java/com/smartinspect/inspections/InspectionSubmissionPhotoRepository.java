package com.smartinspect.inspections;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
interface InspectionSubmissionPhotoRepository extends JpaRepository<InspectionSubmissionPhoto,Long>{
 Optional<InspectionSubmissionPhoto> findByTaskIdAndEmployeeNoAndUploadId(Long taskId,String employeeNo,String uploadId);
 List<InspectionSubmissionPhoto> findByTaskIdAndEmployeeNoAndUsedTrueOrderById(Long taskId,String employeeNo);
 java.util.List<InspectionSubmissionPhoto> findBySubmissionIdOrderById(Long submissionId);
}
