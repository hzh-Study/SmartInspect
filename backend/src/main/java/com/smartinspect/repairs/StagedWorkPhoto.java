package com.smartinspect.repairs;
import jakarta.persistence.*;
@Entity @Table(name="staged_work_photo") class StagedWorkPhoto {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="repair_id") private RepairOrder repair;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(name="upload_id",nullable=false,length=100) private String uploadId;
 @Column(name="content_sha256",nullable=false,length=64) private String digest;
 @Column(name="object_key",nullable=false,length=500) private String key;
 @Column(nullable=false) private boolean used;
 protected StagedWorkPhoto(){}
 StagedWorkPhoto(RepairOrder repair,String employeeNo,String uploadId,String digest,String key){this.repair=repair;this.employeeNo=employeeNo;this.uploadId=uploadId;this.digest=digest;this.key=key;}
 String getDigest(){return digest;} String getKey(){return key;} boolean isUsed(){return used;} void markUsed(){used=true;}
}
