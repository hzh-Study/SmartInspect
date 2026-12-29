package com.smartinspect.repairs;

import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import com.smartinspect.planning.InspectionTask;
import com.smartinspect.planning.InspectionTaskRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Transactional(readOnly=true)
class StatsController {
 private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
 private final EquipmentRepository equipment; private final InspectionTaskRepository tasks; private final RepairOrderRepository repairs; private final RepairEventRepository events;
 StatsController(EquipmentRepository equipment,InspectionTaskRepository tasks,RepairOrderRepository repairs,RepairEventRepository events){this.equipment=equipment;this.tasks=tasks;this.repairs=repairs;this.events=events;}

 @GetMapping("/api/admin/stats")
 StatsView stats(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
                 @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
  LocalDate today=LocalDate.now(ZONE); LocalDate start=from==null?today.withDayOfMonth(1):from; LocalDate end=to==null?today:to;
  if(end.isBefore(start))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"统计结束日期不能早于开始日期");
  OffsetDateTime cutoff=OffsetDateTime.now(ZONE); OffsetDateTime startAt=start.atStartOfDay(ZONE).toOffsetDateTime(); OffsetDateTime endAt=end.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();

  var devices=equipment.findAll().stream().filter(d->!"ARCHIVED".equals(d.getStatus())).toList();
  int normal=0,fault=0,repairing=0,disabled=0;
  for(Equipment device:devices){switch(repairStatus(device)){case "NORMAL"->normal++;case "FAULT"->fault++;case "REPAIRING"->repairing++;default->disabled++;}}

  var allTasks=tasks.findAll();
  var due=allTasks.stream().filter(t->!t.getExecuteDate().isBefore(start)&&!t.getExecuteDate().isAfter(end))
    .filter(t->!List.of("CANCELLED","SYSTEM_DELAY").contains(t.getStatus()))
    .filter(t->!java.time.LocalDateTime.of(t.getExecuteDate(),t.getWindowEnd()).atZone(ZONE).toOffsetDateTime().isAfter(cutoff)).toList();
  int onTime=(int)due.stream().filter(t->"COMPLETED".equals(t.getStatus())&&!t.isWasMissed()).count();
  int late=(int)due.stream().filter(t->"COMPLETED".equals(t.getStatus())&&t.isLateSubmission()).count();
  int missed=Math.max(0,due.size()-onTime); int notSubmitted=Math.max(0,missed-late);
  int systemDelayed=(int)allTasks.stream().filter(t->!t.getExecuteDate().isBefore(start)&&!t.getExecuteDate().isAfter(end)&&"SYSTEM_DELAY".equals(t.getStatus())).count();
  Double completionRate=due.isEmpty()?null:Math.round((onTime+late)*1000.0/due.size())/10.0;
  Double onTimeRate=due.isEmpty()?null:Math.round(onTime*1000.0/due.size())/10.0;
  Double missedRate=due.isEmpty()?null:Math.round(missed*1000.0/due.size())/10.0;
  var missedDetails=due.stream().filter(t->!"COMPLETED".equals(t.getStatus())||t.isWasMissed()).map(TaskSummary::from).toList();
  var systemDetails=allTasks.stream().filter(t->!t.getExecuteDate().isBefore(start)&&!t.getExecuteDate().isAfter(end)&&"SYSTEM_DELAY".equals(t.getStatus())).map(TaskSummary::from).map(SystemDelaySummary::from).toList();
  var overdue=allTasks.stream().filter(t->t.isOverdueAt(cutoff)).map(TaskSummary::from).toList();

  var allRepairs=repairs.findAll();
  var newInPeriod=allRepairs.stream().filter(r->!r.getCreatedAt().isBefore(startAt)&&r.getCreatedAt().isBefore(endAt)).map(RepairSummary::from).toList();
  var pendingAcceptance=allRepairs.stream().filter(r->"PENDING_ACCEPTANCE".equals(r.getStatus())).map(RepairSummary::from).toList();
  var open=allRepairs.stream().filter(r->List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE").contains(r.getStatus())).map(RepairSummary::from).toList();
  var newAssignments=allRepairs.stream().filter(r->"NEW".equals(r.getStatus())).map(RepairSummary::from).toList();
  int completedRepairs=0,closed=0; double hoursSum=0; int hoursCount=0;
  for(RepairOrder order:allRepairs){var approval=approvalTime(order);if(approval!=null&&!approval.isBefore(startAt)&&approval.isBefore(endAt)&&"COMPLETED".equals(order.getStatus())){completedRepairs++;Double h=repairHours(order);if(h!=null){hoursSum+=h;hoursCount++;}}if("CLOSED".equals(order.getStatus())&&approval!=null&&!approval.isBefore(startAt)&&approval.isBefore(endAt))closed++;}
  Double averageRepairHours=hoursCount==0?null:Math.round(hoursSum/hoursCount*10)/10.0;
  return new StatsView(devices.size(),normal,fault,repairing,disabled,start.toString(),end.toString(),cutoff.toString(),due.size(),onTime,late,missed,notSubmitted,completionRate,onTimeRate,missedRate,systemDelayed,overdue.size(),completedRepairs,closed,averageRepairHours,newInPeriod.size(),overdue,missedDetails,systemDetails,pendingAcceptance,newAssignments,open);
 }
 private String repairStatus(Equipment device){if(!"ENABLED".equals(device.getStatus()))return "DISABLED";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("IN_PROGRESS","PENDING_ACCEPTANCE")))return "REPAIRING";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED")))return "FAULT";return "NORMAL";}
 private OffsetDateTime approvalTime(RepairOrder order){return events.findByRepairIdOrderByCreatedAtAsc(order.getId()).stream().filter(e->e.getEventType().startsWith("APPROVED")).map(RepairEvent::getCreatedAt).findFirst().orElse(null);}
 private Double repairHours(RepairOrder order){var list=events.findByRepairIdOrderByCreatedAtAsc(order.getId());OffsetDateTime accepted=list.stream().filter(e->"ACCEPTED".equals(e.getEventType())).map(RepairEvent::getCreatedAt).findFirst().orElse(null);OffsetDateTime approved=approvalTime(order);return accepted==null||approved==null?null:Duration.between(accepted,approved).toMinutes()/60.0;}
 record TaskSummary(Long id,String executeDate,String equipmentCode,String assignee,String status){static TaskSummary from(InspectionTask t){return new TaskSummary(t.getId(),t.getExecuteDate().toString(),t.getEquipment().getCode(),t.getAssigneeEmployeeNo(),t.getStatus());}}
 record RepairSummary(String ticketNo,String deviceCode,String status,String reporter,OffsetDateTime createdAt){static RepairSummary from(RepairOrder r){return new RepairSummary(r.getTicketNo(),r.getEquipment().getCode(),r.getStatus(),r.getReporterEmployeeNo(),r.getCreatedAt());}}
 record StatsView(int equipmentTotal,int normal,int fault,int repairing,int disabled,String from,String to,String cutoff,int dueTasks,int onTimeTasks,int lateTasks,int missedTasks,int notSubmittedTasks,Double completionRate,Double onTimeRate,Double missedRate,int systemDelayedTasks,int overdueTasks,int completedRepairs,int closedRepairs,Double averageRepairHours,int newRepairs,List<TaskSummary> overdueDetails,List<TaskSummary> missedDetails,List<SystemDelaySummary> systemDelayDetails,List<RepairSummary> pendingAcceptanceDetails,List<RepairSummary> newAssignmentDetails,List<RepairSummary> openRepairDetails){}
 record SystemDelaySummary(Long id,String executeDate,String equipmentCode,String assignee,String status){static SystemDelaySummary from(TaskSummary t){return new SystemDelaySummary(t.id(),t.executeDate(),t.equipmentCode(),t.assignee(),t.status());}}
}
