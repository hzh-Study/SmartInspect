package com.smartinspect.planning;
import com.smartinspect.catalog.Equipment;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
@Entity @Table(name="schedule_failure")
public class ScheduleFailure {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="plan_id") private InspectionPlan plan;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="equipment_id") private Equipment equipment;
 @Column(name="execute_date",nullable=false) private LocalDate executeDate;
 @Column(nullable=false,length=500) private String reason;
 @Column(nullable=false) private boolean resolved=false;
 @Column(name="created_at",nullable=false) private OffsetDateTime createdAt=OffsetDateTime.now();
 protected ScheduleFailure(){}
 public ScheduleFailure(InspectionPlan plan,Equipment equipment,LocalDate date,String reason){this.plan=plan;this.equipment=equipment;this.executeDate=date;this.reason=reason;}
 public Long getId(){return id;} public InspectionPlan getPlan(){return plan;} public Equipment getEquipment(){return equipment;} public LocalDate getExecuteDate(){return executeDate;} public String getReason(){return reason;} public boolean isResolved(){return resolved;} public void resolve(){resolved=true;}
}
