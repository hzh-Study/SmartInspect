package com.smartinspect.inspections;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="inspection_followup") class InspectionFollowup {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="item_id",unique=true) private InspectionSubmissionItem item;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(nullable=false,length=20) private String decision;
 @Column(name="repair_ticket_no",nullable=false,length=40) private String ticketNo;
 @Column(name="created_at",nullable=false) private OffsetDateTime createdAt;
 protected InspectionFollowup(){}
 InspectionFollowup(InspectionSubmissionItem item,String employeeNo,String decision,String ticketNo){this.item=item;this.employeeNo=employeeNo;this.decision=decision;this.ticketNo=ticketNo;createdAt=OffsetDateTime.now();}
}
