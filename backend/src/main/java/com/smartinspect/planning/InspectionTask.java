package com.smartinspect.planning;
import com.smartinspect.catalog.Equipment;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
@Entity @Table(name="inspection_task", uniqueConstraints=@UniqueConstraint(name="uk_task_plan_equipment_day",columnNames={"plan_id","equipment_id","execute_date"}))
public class InspectionTask {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="plan_id") private InspectionPlan plan;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="equipment_id") private Equipment equipment;
 @Column(name="execute_date",nullable=false) private LocalDate executeDate;
 @Column(name="window_start",nullable=false) private LocalTime windowStart;
 @Column(name="window_end",nullable=false) private LocalTime windowEnd;
 @Column(name="assignee_employee_no",nullable=false,length=64) private String assigneeEmployeeNo;
 @Column(nullable=false,length=20) private String status="PENDING";
 @Column(name="system_delayed",nullable=false) private boolean systemDelayed=false;
 @Column(name="canceled_reason",length=500) private String canceledReason;
 @Column(name="canceled_by",length=64) private String canceledBy;
 @Column(name="canceled_at") private java.time.OffsetDateTime canceledAt;
 @Column(name="completed_at") private java.time.OffsetDateTime completedAt;
 @Column(name="was_missed",nullable=false) private boolean wasMissed=false;
 @Column(name="late_submission",nullable=false) private boolean lateSubmission=false;
 @Column(name="late_reason",length=500) private String lateReason;
 @OneToMany(mappedBy="task",cascade=CascadeType.ALL,orphanRemoval=true,fetch=FetchType.EAGER) private List<TaskItemSnapshot> items=new ArrayList<>();
 protected InspectionTask(){}
 public InspectionTask(InspectionPlan plan,Equipment equipment,LocalDate executeDate){this.plan=plan;this.equipment=equipment;this.executeDate=executeDate;this.windowStart=plan.getWindowStart();this.windowEnd=plan.getWindowEnd();this.assigneeEmployeeNo=plan.getAssigneeEmployeeNo();}
 public void addItem(String name,String standard,int order){items.add(new TaskItemSnapshot(this,name,standard,order));}
 public void complete(boolean late,String reason){this.status="COMPLETED";this.completedAt=java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"));if(late){this.wasMissed=true;this.lateSubmission=true;this.lateReason=reason;}} public void markSystemDelayed(){this.systemDelayed=true;this.status="SYSTEM_DELAY";} public void cancel(String reason,String actor){this.status="CANCELLED";this.canceledReason=reason;this.canceledBy=actor;this.canceledAt=java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"));}
 public Long getId(){return id;} public LocalDate getExecuteDate(){return executeDate;} public LocalTime getWindowStart(){return windowStart;} public LocalTime getWindowEnd(){return windowEnd;} public String getAssigneeEmployeeNo(){return assigneeEmployeeNo;} public String getStatus(){return status;} public boolean isSystemDelayed(){return systemDelayed;} public String getCanceledReason(){return canceledReason;} public String getCanceledBy(){return canceledBy;} public boolean isWasMissed(){return wasMissed;} public boolean isLateSubmission(){return lateSubmission;} public String getLateReason(){return lateReason;} public boolean isOverdueAt(java.time.OffsetDateTime now){return ("PENDING".equals(status)||"SYSTEM_DELAY".equals(status)) && java.time.LocalDateTime.of(executeDate,windowEnd).atZone(java.time.ZoneId.of("Asia/Shanghai")).toOffsetDateTime().isBefore(now); } public Equipment getEquipment(){return equipment;} public List<TaskItemSnapshot> getItems(){return items;}
 public void handover(String employee){assigneeEmployeeNo=employee;}
}





