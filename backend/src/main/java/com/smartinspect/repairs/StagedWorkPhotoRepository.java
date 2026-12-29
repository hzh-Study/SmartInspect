package com.smartinspect.repairs;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
interface StagedWorkPhotoRepository extends JpaRepository<StagedWorkPhoto,Long>{Optional<StagedWorkPhoto> findByRepairIdAndEmployeeNoAndUploadId(Long repairId,String employeeNo,String uploadId);}
