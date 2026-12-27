package com.smartinspect.repairs;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity @Table(name="repair_event")
class RepairEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="repair_id") private RepairOrder repair;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(name="event_type",nullable=false,length=30) private String eventType;
 @Column(nullable=false,length=6500) private String detail;
 @Column(name="created_at",nullable=false) private OffsetDateTime createdAt;
 protected RepairEvent(){}
 RepairEvent(RepairOrder repair,String employeeNo,String eventType,String detail){this.repair=repair;this.employeeNo=employeeNo;this.eventType=eventType;this.detail=detail;this.createdAt=OffsetDateTime.now();}
 String getEmployeeNo(){return employeeNo;} String getEventType(){return eventType;} String getDetail(){return detail;} OffsetDateTime getCreatedAt(){return createdAt;}
}
