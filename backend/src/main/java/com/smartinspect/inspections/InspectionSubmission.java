package com.smartinspect.inspections;

import com.smartinspect.planning.InspectionTask;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
@Entity @Table(name="inspection_submission")
public class InspectionSubmission {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="task_id",unique=true) private InspectionTask task;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(name="submitted_at",nullable=false) private OffsetDateTime submittedAt;
 @Column(name="verification_method",length=10) private String verificationMethod;
 @Column(name="manual_reason",length=500) private String manualReason;
 @Column(name="client_submission_id",length=100) private String clientSubmissionId;
 @OneToMany(mappedBy="submission",cascade=CascadeType.ALL,orphanRemoval=true,fetch=FetchType.EAGER) private List<InspectionSubmissionItem> items=new ArrayList<>();
 protected InspectionSubmission(){}
 public InspectionSubmission(InspectionTask task,String employeeNo,OffsetDateTime submittedAt){this.task=task;this.employeeNo=employeeNo;this.submittedAt=submittedAt;}
 public void addItem(Long snapshotId,String name,String standard,String outcome,String description,String decision,String reason,String ticket){InspectionSubmissionItem item=new InspectionSubmissionItem(this,snapshotId,name,standard,outcome,description);item.setDecision(decision,reason);item.setRepairTicketNo(ticket);items.add(item);}
 public Long getId(){return id;} public InspectionTask getTask(){return task;} public String getEmployeeNo(){return employeeNo;} public OffsetDateTime getSubmittedAt(){return submittedAt;} public List<InspectionSubmissionItem> getItems(){return items;}
 public void setVerification(String method,String reason){verificationMethod=method;manualReason=reason;}
 public void setClientSubmissionId(String id){clientSubmissionId=id;}
 public String getClientSubmissionId(){return clientSubmissionId;}
 public String getVerificationMethod(){return verificationMethod;} public String getManualReason(){return manualReason;}
}
