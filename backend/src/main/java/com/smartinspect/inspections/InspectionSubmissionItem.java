package com.smartinspect.inspections;
import jakarta.persistence.*;
@Entity @Table(name="inspection_submission_item")
public class InspectionSubmissionItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="submission_id") private InspectionSubmission submission;
 @Column(name="task_item_snapshot_id",nullable=false) private Long taskItemSnapshotId;
 @Column(nullable=false,length=160) private String name;
 @Column(nullable=false,length=500) private String standard;
 @Column(nullable=false,length=20) private String outcome;
 @Column(length=1000) private String description;
 @Column(length=20) private String decision;
 @Column(name="decision_reason",length=1000) private String decisionReason;
 @Column(name="repair_ticket_no",length=40) private String repairTicketNo;
 protected InspectionSubmissionItem(){}
 public InspectionSubmissionItem(InspectionSubmission submission,Long taskItemSnapshotId,String name,String standard,String outcome,String description){this.submission=submission;this.taskItemSnapshotId=taskItemSnapshotId;this.name=name;this.standard=standard;this.outcome=outcome;this.description=description;}
 public Long getId(){return id;} public Long getTaskItemSnapshotId(){return taskItemSnapshotId;} public String getName(){return name;} public String getStandard(){return standard;} public String getOutcome(){return outcome;} public String getDescription(){return description;}
 public void setDecision(String decision,String reason){this.decision=decision;this.decisionReason=reason;} public String getDecision(){return decision;} public String getDecisionReason(){return decisionReason;}
 public void setRepairTicketNo(String ticket){repairTicketNo=ticket;} public String getRepairTicketNo(){return repairTicketNo;}
 public InspectionSubmission getSubmission(){return submission;}
}
