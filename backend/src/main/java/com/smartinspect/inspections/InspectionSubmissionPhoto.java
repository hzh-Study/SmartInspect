package com.smartinspect.inspections;
import com.smartinspect.planning.InspectionTask;
import jakarta.persistence.*;
@Entity @Table(name="inspection_submission_photo")
class InspectionSubmissionPhoto {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="task_id") private InspectionTask task;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="submission_id") private InspectionSubmission submission;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(name="upload_id",nullable=false,length=100) private String uploadId;
 @Column(name="content_sha256",nullable=false,length=64) private String digest;
 @Column(name="object_key",nullable=false,length=500) private String objectKey;
 @Column(nullable=false) private boolean used;
 protected InspectionSubmissionPhoto(){}
 InspectionSubmissionPhoto(InspectionTask task,String employeeNo,String uploadId,String digest,String objectKey){this.task=task;this.employeeNo=employeeNo;this.uploadId=uploadId;this.digest=digest;this.objectKey=objectKey;}
 String getDigest(){return digest;} String getObjectKey(){return objectKey;} boolean isUsed(){return used;}
 void attach(InspectionSubmission submission){this.submission=submission;used=true;}
}
