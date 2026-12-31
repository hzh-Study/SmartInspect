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
  Double faultRate=devices.isEmpty()?null:Math.round((fault+repairing)*1000.0/devices.size())/10.0;
  var workloadRepairs=allRepairs.stream().filter(r->!r.getCreatedAt().isBefore(startAt)&&r.getCreatedAt().isBefore(endAt)).filter(r->r.getTechnicianEmployeeNo()!=null&&!r.getTechnicianEmployeeNo().isBlank()).toList();
  var workloads=workloadRepairs.stream().collect(java.util.stream.Collectors.groupingBy(RepairOrder::getTechnicianEmployeeNo,java.util.TreeMap::new,java.util.stream.Collectors.toList())).entrySet().stream().map(entry->{var assigned=entry.getValue();int active=(int)assigned.stream().filter(r->List.of("ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE").contains(r.getStatus())).count();int finished=(int)assigned.stream().filter(r->List.of("COMPLETED","CLOSED").contains(r.getStatus())).count();return new TechnicianWorkload(entry.getKey(),assigned.size(),active,finished);}).toList();
  return new StatsView(devices.size(),normal,fault,repairing,disabled,faultRate,workloads,start.toString(),end.toString(),cutoff.toString(),due.size(),onTime,late,missed,notSubmitted,completionRate,onTimeRate,missedRate,systemDelayed,overdue.size(),completedRepairs,closed,averageRepairHours,newInPeriod.size(),overdue,missedDetails,systemDetails,pendingAcceptance,newAssignments,open);
 }
 @GetMapping(value="/api/admin/stats/export",produces="text/csv;charset=UTF-8")
 org.springframework.http.ResponseEntity<byte[]> export(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
                 @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
  StatsView s=stats(from,to);StringBuilder csv=new StringBuilder("\uFEFF指标,数值,统计范围,统计口径\r\n");
  row(csv,"设备总数",s.equipmentTotal(),s.from()+" 至 "+s.to(),"当前未归档设备；不按日期回溯");
  row(csv,"正常设备",s.normal(),s.from()+" 至 "+s.to(),"当前状态");row(csv,"故障设备",s.fault(),s.from()+" 至 "+s.to(),"当前状态");row(csv,"维修中设备",s.repairing(),s.from()+" 至 "+s.to(),"当前状态");row(csv,"停用设备",s.disabled(),s.from()+" 至 "+s.to(),"当前状态");
  row(csv,"故障设备率",percent(s.faultRate()),s.from()+" 至 "+s.to(),"当前故障设备与维修中设备 / 当前未归档设备；当前状态快照");
  row(csv,"应检数",s.dueTasks(),s.from()+" 至 "+s.to(),"截止时间在区间内且已到期，排除取消和系统延迟任务");
  row(csv,"按时完成",s.onTimeTasks(),s.from()+" 至 "+s.to(),"应检中按时完成任务");row(csv,"逾期补交",s.lateTasks(),s.from()+" 至 "+s.to(),"应检中逾期后补交任务");row(csv,"漏检数",s.missedTasks(),s.from()+" 至 "+s.to(),"应检数减按时完成数，含后续补交");row(csv,"尚未补交",s.notSubmittedTasks(),s.from()+" 至 "+s.to(),"漏检数减逾期补交数");
  row(csv,"巡检完成率",percent(s.completionRate()),s.from()+" 至 "+s.to(),"(按时完成 + 逾期补交) / 应检数");row(csv,"按时完成率",percent(s.onTimeRate()),s.from()+" 至 "+s.to(),"按时完成 / 应检数");
  row(csv,"系统延迟任务",s.systemDelayedTasks(),s.from()+" 至 "+s.to(),"因系统调度失败待补跑");row(csv,"区间新报修",s.newRepairs(),s.from()+" 至 "+s.to(),"按服务端受理时间计数");row(csv,"区间验收通过工单",s.completedRepairs(),s.from()+" 至 "+s.to(),"按最终验收时间计数");row(csv,"区间关闭工单",s.closedRepairs(),s.from()+" 至 "+s.to(),"不纳入平均维修时长");row(csv,"平均处理时长（小时）",s.averageRepairHours()==null?"—":s.averageRepairHours(),s.from()+" 至 "+s.to(),"首次接单至最终验收的自然时长");
  s.technicianWorkloads().forEach(w->{row(csv,"人员工单数 - "+w.employeeNo(),w.assignedRepairs(),s.from()+" 至 "+s.to(),"区间内受理且当前分派给该维修人员的工单数");row(csv,"人员未结束工单 - "+w.employeeNo(),w.activeRepairs(),s.from()+" 至 "+s.to(),"ASSIGNED、IN_PROGRESS、PENDING_ACCEPTANCE 状态数");row(csv,"人员已完成工单 - "+w.employeeNo(),w.completedRepairs(),s.from()+" 至 "+s.to(),"COMPLETED 或 CLOSED 状态数");});
  csv.append("\r\n明细类型,任务或工单,设备,责任人或报修人,状态\r\n");
  s.missedDetails().forEach(d->csv.append(csv("漏检任务")).append(',').append(csv(d.id())).append(',').append(csv(d.equipmentCode())).append(',').append(csv(d.assignee())).append(',').append(csv(d.status())).append("\r\n"));
  s.systemDelayDetails().forEach(d->csv.append(csv("系统延迟任务")).append(',').append(csv(d.id())).append(',').append(csv(d.equipmentCode())).append(',').append(csv(d.assignee())).append(',').append(csv(d.status())).append("\r\n"));
  s.openRepairDetails().forEach(d->csv.append(csv("未结束工单")).append(',').append(csv(d.ticketNo())).append(',').append(csv(d.deviceCode())).append(',').append(csv(d.reporter())).append(',').append(csv(d.status())).append("\r\n"));
  return org.springframework.http.ResponseEntity.ok().header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=smartinspect-report.csv; filename*=UTF-8''smartinspect-report-"+s.from()+"-"+s.to()+".csv").body(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
 }
 private String percent(Double value){return value==null?"—":value+"%";}
 private void row(StringBuilder csv,String metric,Object value,String range,String definition){csv.append(csv(metric)).append(',').append(csv(value)).append(',').append(csv(range)).append(',').append(csv(definition)).append("\r\n");}
 private String csv(Object value){String text=String.valueOf(value);if(!text.isEmpty()&&"=+-@\t".indexOf(text.charAt(0))>=0)text="'"+text;return "\""+text.replace("\"","\"\"")+"\"";}
 private String repairStatus(Equipment device){if(!"ENABLED".equals(device.getStatus()))return "DISABLED";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("IN_PROGRESS","PENDING_ACCEPTANCE")))return "REPAIRING";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED")))return "FAULT";return "NORMAL";}
 private OffsetDateTime approvalTime(RepairOrder order){return events.findByRepairIdOrderByCreatedAtAsc(order.getId()).stream().filter(e->e.getEventType().startsWith("APPROVED")).map(RepairEvent::getCreatedAt).findFirst().orElse(null);}
 private Double repairHours(RepairOrder order){var list=events.findByRepairIdOrderByCreatedAtAsc(order.getId());OffsetDateTime accepted=list.stream().filter(e->"ACCEPTED".equals(e.getEventType())).map(RepairEvent::getCreatedAt).findFirst().orElse(null);OffsetDateTime approved=approvalTime(order);return accepted==null||approved==null?null:Duration.between(accepted,approved).toMinutes()/60.0;}
 record TaskSummary(Long id,String executeDate,String equipmentCode,String assignee,String status){static TaskSummary from(InspectionTask t){return new TaskSummary(t.getId(),t.getExecuteDate().toString(),t.getEquipment().getCode(),t.getAssigneeEmployeeNo(),t.getStatus());}}
 record RepairSummary(String ticketNo,String deviceCode,String status,String reporter,OffsetDateTime createdAt){static RepairSummary from(RepairOrder r){return new RepairSummary(r.getTicketNo(),r.getEquipment().getCode(),r.getStatus(),r.getReporterEmployeeNo(),r.getCreatedAt());}}
 record StatsView(int equipmentTotal,int normal,int fault,int repairing,int disabled,Double faultRate,List<TechnicianWorkload> technicianWorkloads,String from,String to,String cutoff,int dueTasks,int onTimeTasks,int lateTasks,int missedTasks,int notSubmittedTasks,Double completionRate,Double onTimeRate,Double missedRate,int systemDelayedTasks,int overdueTasks,int completedRepairs,int closedRepairs,Double averageRepairHours,int newRepairs,List<TaskSummary> overdueDetails,List<TaskSummary> missedDetails,List<SystemDelaySummary> systemDelayDetails,List<RepairSummary> pendingAcceptanceDetails,List<RepairSummary> newAssignmentDetails,List<RepairSummary> openRepairDetails){}
 record TechnicianWorkload(String employeeNo,int assignedRepairs,int activeRepairs,int completedRepairs){}
 record SystemDelaySummary(Long id,String executeDate,String equipmentCode,String assignee,String status){static SystemDelaySummary from(TaskSummary t){return new SystemDelaySummary(t.id(),t.executeDate(),t.equipmentCode(),t.assignee(),t.status());}}
}
