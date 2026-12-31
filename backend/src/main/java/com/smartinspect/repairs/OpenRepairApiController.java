package com.smartinspect.repairs;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/open/v1")
class OpenRepairApiController {
    private final RepairOrderRepository repairs;private final StatsController stats;
    OpenRepairApiController(RepairOrderRepository repairs,StatsController stats){this.repairs=repairs;this.stats=stats;}
    @GetMapping("/repairs") List<RepairView> repairs(){return repairs.findAll().stream().map(r->new RepairView(r.getTicketNo(),r.getEquipment().getCode(),r.getDescription(),r.getStatus(),r.getCreatedAt())).toList();}
    @GetMapping("/reports/stats") StatsSummary stats(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){var s=stats.stats(from,to);return new StatsSummary(s.from(),s.to(),s.equipmentTotal(),s.dueTasks(),s.onTimeTasks(),s.lateTasks(),s.missedTasks(),s.completionRate(),s.onTimeRate(),s.newRepairs(),s.completedRepairs(),s.openRepairDetails().size());}
    record RepairView(String ticketNo,String equipmentCode,String description,String status,java.time.OffsetDateTime createdAt){}
    record StatsSummary(String from,String to,int equipmentTotal,int dueTasks,int onTimeTasks,int lateTasks,int missedTasks,Double completionRate,Double onTimeRate,int newRepairs,int completedRepairs,int openRepairs){}
}
