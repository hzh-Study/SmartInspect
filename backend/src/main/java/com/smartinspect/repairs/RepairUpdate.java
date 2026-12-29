package com.smartinspect.repairs;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity @Table(name="repair_update")
class RepairUpdate {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="repair_id") private RepairOrder repair;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(nullable=false,length=2000) private String description;
 @Column(name="created_at",nullable=false) private OffsetDateTime createdAt;
 protected RepairUpdate() {}
 RepairUpdate(RepairOrder repair,String employeeNo,String description,OffsetDateTime createdAt){this.repair=repair;this.employeeNo=employeeNo;this.description=description;this.createdAt=createdAt;}
 String getEmployeeNo(){return employeeNo;} String getDescription(){return description;} OffsetDateTime getCreatedAt(){return createdAt;}
}
