package com.smartinspect.auth;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="account_audit") class AccountAudit {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="employee_no",nullable=false,length=64) private String employeeNo;
 @Column(nullable=false,length=64) private String actor;
 @Column(nullable=false,length=40) private String action;
 @Column(nullable=false,length=1000) private String reason;
 @Column(name="created_at",nullable=false) private OffsetDateTime createdAt;
 protected AccountAudit(){}
 AccountAudit(String employeeNo,String actor,String action,String reason){this.employeeNo=employeeNo;this.actor=actor;this.action=action;this.reason=reason;createdAt=OffsetDateTime.now();}
 public String getEmployeeNo(){return employeeNo;}
 public String getAction(){return action;}
}
