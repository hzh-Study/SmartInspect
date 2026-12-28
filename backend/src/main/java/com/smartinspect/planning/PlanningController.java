package com.smartinspect.planning;

import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import com.smartinspect.catalog.InspectionItemRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Transactional
class PlanningController {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private final InspectionPlanRepository plans;
    private final InspectionTaskRepository tasks;
    private final ScheduleFailureRepository failures;
    private final EquipmentRepository equipment;
    private final InspectionItemRepository items;
    private final AppUserRepository users;
    private final com.smartinspect.repairs.RepairOrderRepository repairs;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    PlanningController(InspectionPlanRepository plans, InspectionTaskRepository tasks, ScheduleFailureRepository failures,
            EquipmentRepository equipment, InspectionItemRepository items, AppUserRepository users,com.smartinspect.repairs.RepairOrderRepository repairs, org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.plans=plans; this.tasks=tasks; this.failures=failures; this.equipment=equipment; this.items=items; this.users=users; this.repairs=repairs; this.jdbc=jdbc;
    }

    @GetMapping("/api/admin/plans")
    List<PlanView> listPlans() { return plans.findAll().stream().map(PlanView::from).toList(); }

    @PostMapping("/api/admin/plans") @ResponseStatus(HttpStatus.CREATED)
    PlanView create(@Valid @RequestBody CreatePlan input, Authentication actor) {
        if (!input.frequency().equals("DAILY") && !input.frequency().equals("WEEKLY")) throw bad("计划频率无效");
        if (input.validTo()!=null && input.validTo().isBefore(input.validFrom())) throw bad("结束日期不能早于开始日期");
        if (input.frequency().equals("WEEKLY") && input.weekdays().isEmpty()) throw bad("每周计划至少选择一天");
        if (input.weekdays().stream().anyMatch(day -> day < 1 || day > 7)) throw bad("星期值必须在 1 到 7 之间");
        if (input.windowEnd().compareTo(input.windowStart()) <= 0) throw bad("巡检时间窗口必须在同一天内且结束时间晚于开始时间");
        String enterprise = (String) actor.getDetails();
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, enterprise);
        jdbc.queryForObject("select set_config('smartinspect.employee_no', ?, true)", String.class, actor.getName());
        AppUser assignee=users.findByEnterpriseCodeAndEmployeeNo(enterprise, input.assigneeEmployeeNo()).filter(AppUser::isEnabled)
                .filter(u->u.hasRole(Role.INSPECTOR) || Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM app_user_custom_role ur JOIN custom_role r ON r.id=ur.role_id JOIN custom_role_permission p ON p.role_id=r.id WHERE ur.user_id=? AND r.enterprise_code=? AND p.permission='INSPECTION_WRITE')", Boolean.class, u.getId(), enterprise)))
                .orElseThrow(()->bad("巡检员账号无效或未授予巡检权限"));
        InspectionPlan plan=new InspectionPlan(enterprise,input.name(),input.frequency(),input.weekdays().stream().sorted().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")),input.validFrom(),input.validTo(),input.windowStart(),input.windowEnd(),assignee.getEmployeeNo());
        for(Long id:input.equipmentIds()){
            Equipment device=equipment.findById(id).filter(e->"ENABLED".equals(e.getStatus())).orElseThrow(()->bad("计划中的设备无效或已停用"));
            Boolean withinAssigneeScope=jdbc.queryForObject("SELECT business_scope_allows(?, (SELECT department_id FROM app_user WHERE enterprise_code=? AND employee_no=?), ?)", Boolean.class, enterprise, enterprise, assignee.getEmployeeNo(), device.getLocation().getId());
            if(!Boolean.TRUE.equals(withinAssigneeScope))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"计划员工和设备不在同一有效授权范围");
            if(items.findByEquipmentIdOrderBySortOrder(id).isEmpty()) throw bad("每台设备至少需要一个检查项");
            plan.addDevice(device);
        }
        jdbc.queryForObject("select set_config('smartinspect.plan_create', 'true', true)", String.class);
        InspectionPlan saved=plans.saveAndFlush(plan);
        jdbc.queryForObject("select set_config('smartinspect.plan_create', 'false', true)", String.class);
        return PlanView.from(saved);
    }

    @GetMapping("/api/admin/plans/{planId}/preview")
    Preview preview(@PathVariable Long planId) {
        InspectionPlan plan=requirePlan(planId); LocalDate start=firstDate(plan, null); List<PlannedTask> next=new ArrayList<>(); java.util.Set<String> conflicts=new java.util.LinkedHashSet<>();
        for(int offset=0;offset<14 && next.size()<14;offset++){
            LocalDate date=start.plusDays(offset); if(afterPlanEnd(plan,date)) break;
            if(matches(plan,date)) for(PlanEquipment entry:plan.getDevices()) {
                if(!"ENABLED".equals(entry.getEquipment().getStatus())) continue;
                next.add(new PlannedTask(date,entry.getEquipment().getCode(),plan.getAssigneeEmployeeNo(),plan.getWindowStart(),plan.getWindowEnd()));
                for(InspectionPlan other:plans.findAll()) if(other.isActive()&&other.getId().equals(plan.getId())==false&&matches(other,date)&&other.getDevices().stream().anyMatch(d->d.getEquipment().getId().equals(entry.getEquipment().getId()))&&plan.getWindowStart().isBefore(other.getWindowEnd())&&other.getWindowStart().isBefore(plan.getWindowEnd())) conflicts.add(date+" "+entry.getEquipment().getCode()+" 与计划“"+other.getName()+"”时间重叠");
            }
        }
        return new Preview(plan.getId(),next,next.size(),List.copyOf(conflicts));
    }

    @PostMapping("/api/admin/plans/{planId}/publish")
    PublishResult publish(@PathVariable Long planId, @RequestParam(required=false) LocalDate fromDate, @RequestParam(required=false) LocalDate throughDate) {
        InspectionPlan plan=requirePlan(planId); LocalDate start=firstDate(plan,fromDate); LocalDate end=throughDate==null?start.plusDays(13):throughDate;
        if(end.isBefore(start)) throw bad("补跑结束日期不能早于开始日期");
        if(plan.getValidTo()!=null&&end.isAfter(plan.getValidTo())) end=plan.getValidTo();
        int created=0; List<String> failureMessages=new ArrayList<>();
        for(LocalDate date=start;!date.isAfter(end);date=date.plusDays(1)){
            if(!matches(plan,date)) continue;
            for(PlanEquipment entry:plan.getDevices()){
                Equipment device=entry.getEquipment();
                if(tasks.existsByPlanIdAndEquipmentIdAndExecuteDate(planId,device.getId(),date)) continue;
                if(!"ENABLED".equals(device.getStatus())) { recordFailure(plan,device,date,"设备未启用"); failureMessages.add(date+" "+device.getCode()+": 设备未启用"); continue; }
                List<com.smartinspect.catalog.InspectionItem> standard=items.findByEquipmentIdOrderBySortOrder(device.getId());
                if(standard.isEmpty()) { recordFailure(plan,device,date,"设备没有检查项"); failureMessages.add(date+" "+device.getCode()+": 设备没有检查项"); continue; }
                InspectionTask task=new InspectionTask(plan,device,date);
                standard.forEach(item->task.addItem(item.getName(),item.getStandard(),item.getSortOrder()));
                if(java.time.LocalDateTime.of(date,plan.getWindowEnd()).isBefore(java.time.LocalDateTime.now(BUSINESS_ZONE))) task.markSystemDelayed();
                tasks.save(task); created++;
            }
        }
        return new PublishResult(planId,created,failureMessages);
    }

    @GetMapping("/api/admin/schedule-failures")
    List<FailureView> listFailures() { return failures.findByResolvedFalseOrderByExecuteDateAsc().stream().map(FailureView::from).toList(); }

    @PostMapping("/api/admin/plans/{planId}/retry")
    RetryResult retry(@PathVariable Long planId,@RequestParam LocalDate date) {
        InspectionPlan plan=requirePlan(planId); List<ScheduleFailure> pending=failures.findByPlanIdAndExecuteDateAndResolvedFalse(planId,date); int created=0;
        for(ScheduleFailure failure:pending){
            Equipment device=failure.getEquipment(); List<com.smartinspect.catalog.InspectionItem> standard=items.findByEquipmentIdOrderBySortOrder(device.getId());
            if(!"ENABLED".equals(device.getStatus())||standard.isEmpty()) continue;
            if(!tasks.existsByPlanIdAndEquipmentIdAndExecuteDate(planId,device.getId(),date)){
                InspectionTask task=new InspectionTask(plan,device,date); standard.forEach(item->task.addItem(item.getName(),item.getStandard(),item.getSortOrder()));
                if(java.time.LocalDateTime.of(date,plan.getWindowEnd()).isBefore(java.time.LocalDateTime.now(BUSINESS_ZONE))) task.markSystemDelayed(); tasks.save(task); created++;
            }
            failure.resolve();
        }
        return new RetryResult(planId,date,created,pending.stream().filter(f->!f.isResolved()).map(FailureView::from).toList());
    }

    @GetMapping("/api/admin/tasks")
    List<TaskView> listTasks(@RequestParam(required=false) LocalDate date,@RequestParam(required=false) String employeeNo,@RequestParam(required=false) String location,@RequestParam(required=false) String status) {
        return tasks.findAllByOrderByExecuteDateAscWindowStartAsc().stream()
            .filter(t->date==null||t.getExecuteDate().equals(date))
            .filter(t->employeeNo==null||employeeNo.isBlank()||t.getAssigneeEmployeeNo().equals(employeeNo))
            .filter(t->location==null||location.isBlank()||t.getEquipment().getLocation().getName().contains(location))
            .filter(t->status==null||status.isBlank()||t.getStatus().equals(status))
            .map(TaskView::from).toList();
    }

    @PostMapping("/api/admin/plans/{planId}/pause")
    PlanView pause(@PathVariable Long planId){InspectionPlan plan=requirePlan(planId);plan.setActive(false);return PlanView.from(plan);}
    @PostMapping("/api/admin/plans/{planId}/resume")
    PlanView resume(@PathVariable Long planId){InspectionPlan plan=requirePlan(planId);plan.setActive(true);return PlanView.from(plan);}

    @PutMapping("/api/admin/plans/{planId}")
    PlanView update(@PathVariable Long planId,@Valid @RequestBody UpdatePlan input){
        InspectionPlan plan=requirePlan(planId);
        if(input.frequency()!=null&&!input.frequency().equals("DAILY")&&!input.frequency().equals("WEEKLY"))throw bad("计划频率无效");
        if(input.weekdays()!=null&&(input.weekdays().isEmpty()||input.weekdays().stream().anyMatch(day->day<1||day>7)))throw bad("星期值必须在 1 到 7 之间");
        if(input.windowStart()!=null&&input.windowEnd()!=null&&input.windowEnd().compareTo(input.windowStart())<=0)throw bad("巡检时间窗口无效");
        if(input.assigneeEmployeeNo()!=null){users.findByEmployeeNo(input.assigneeEmployeeNo()).filter(AppUser::isEnabled).filter(u->u.hasRole(Role.INSPECTOR)).orElseThrow(()->bad("巡检员账号无效"));}
        String weekdays=input.weekdays()==null?null:input.weekdays().stream().sorted().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
        plan.update(input.name(),input.frequency(),weekdays,input.validFrom(),input.validTo(),input.windowStart(),input.windowEnd(),input.assigneeEmployeeNo());
        return PlanView.from(plan);
    }

    @PostMapping("/api/admin/tasks/{taskId}/cancel")
    TaskView cancel(@PathVariable Long taskId,@Valid @RequestBody CancelTask input,Authentication authentication) {
        InspectionTask task=tasks.findById(taskId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"任务不存在"));
        if(!"PENDING".equals(task.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"当前任务状态不可取消");
        LocalDateTime deadline=LocalDateTime.of(task.getExecuteDate(),task.getWindowEnd());
        if(LocalDateTime.now(BUSINESS_ZONE).isAfter(deadline)) throw new ResponseStatusException(HttpStatus.CONFLICT,"截止后不可取消任务");
        task.cancel(input.reason(),authentication.getName()); return TaskView.from(task);
    }

    @GetMapping("/api/admin/tasks/overdue")
    List<TaskView> overdueForAdmin() { java.time.OffsetDateTime now=java.time.OffsetDateTime.now(BUSINESS_ZONE); return tasks.findAllByOrderByExecuteDateAscWindowStartAsc().stream().filter(t->t.isOverdueAt(now)).map(TaskView::from).toList(); }

    @GetMapping("/api/tasks/mine/overdue")
    List<TaskView> overdueMine(Authentication authentication) { java.time.OffsetDateTime now=java.time.OffsetDateTime.now(BUSINESS_ZONE); return tasks.findAllByOrderByExecuteDateAscWindowStartAsc().stream().filter(t->t.getAssigneeEmployeeNo().equals(authentication.getName())&&t.isOverdueAt(now)).map(TaskView::from).toList(); }

    @GetMapping("/api/inspections/preload")
    PreloadView preload(@RequestParam(required=false) LocalDate date, Authentication authentication) {
        LocalDate target=date==null?LocalDate.now(BUSINESS_ZONE):date;
        java.util.Map<Long,TaskView> merged=new java.util.LinkedHashMap<>();
        for(InspectionTask task:tasks.findByAssigneeEmployeeNoAndExecuteDateOrderByWindowStart(authentication.getName(),target)){TaskView view=TaskView.from(task);merged.put(view.id(),view);}
        java.time.OffsetDateTime now=java.time.OffsetDateTime.now(BUSINESS_ZONE);
        for(InspectionTask task:tasks.findAllByOrderByExecuteDateAscWindowStartAsc().stream()
                .filter(t->t.getAssigneeEmployeeNo().equals(authentication.getName())&&t.isOverdueAt(now)).toList()){TaskView view=TaskView.from(task);merged.putIfAbsent(view.id(),view);}
        java.util.Map<String,PreloadDevice> devices=new java.util.LinkedHashMap<>();
        java.util.List<PreloadRepair> open=new java.util.ArrayList<>();
        for(TaskView task:merged.values()){
            if(devices.containsKey(task.equipmentCode())) continue;
            var device=equipment.findByCode(task.equipmentCode()).orElseThrow();
            var standard=items.findByEquipmentIdOrderBySortOrder(device.getId());
            devices.put(device.getCode(),new PreloadDevice(device.getCode(),device.getName(),device.getCategory().getName(),device.getLocation().getName(),device.getStatus(),repairStatus(device),standard.stream().map(i->new PreloadItem(i.getName(),i.getStandard(),i.getSortOrder())).toList()));
            repairs.findByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE"))
                .forEach(r->open.add(new PreloadRepair(r.getTicketNo(),device.getCode(),r.getDescription(),r.getStatus())));
        }
        return new PreloadView(new ArrayList<>(merged.values()),new ArrayList<>(devices.values()),open,now);
    }

    @GetMapping("/api/tasks/mine")
    List<TaskView> mine(@RequestParam(required=false) LocalDate date, Authentication authentication) {
        LocalDate target=date==null?LocalDate.now(BUSINESS_ZONE):date;
        return tasks.findByAssigneeEmployeeNoAndExecuteDateOrderByWindowStart(authentication.getName(),target).stream().map(TaskView::from).toList();
    }
    private void recordFailure(InspectionPlan plan,Equipment device,LocalDate date,String reason){if(!failures.existsByPlanIdAndEquipmentIdAndExecuteDateAndResolvedFalse(plan.getId(),device.getId(),date)) failures.save(new ScheduleFailure(plan,device,date,reason));}
    private LocalDate firstDate(InspectionPlan plan,LocalDate requested){LocalDate today=LocalDate.now(BUSINESS_ZONE);LocalDate start=requested==null?(today.isAfter(plan.getValidFrom())?today:plan.getValidFrom()):(requested.isAfter(plan.getValidFrom())?requested:plan.getValidFrom());return start;}
    private boolean afterPlanEnd(InspectionPlan plan,LocalDate date){return plan.getValidTo()!=null&&date.isAfter(plan.getValidTo());}
    private boolean matches(InspectionPlan plan,LocalDate date){if(date.isBefore(plan.getValidFrom()))return false;return switch(plan.getFrequency()){case "DAILY"->true;case "WEEKLY"->java.util.Arrays.stream(plan.getWeekdays().split(",")).anyMatch(day->Integer.parseInt(day)==date.getDayOfWeek().getValue());default->false;};}
    private InspectionPlan requirePlan(Long id){return plans.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"计划不存在"));}
    private ResponseStatusException bad(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}

    record CreatePlan(@NotBlank String name,@NotBlank String frequency,@NotEmpty Set<Integer> weekdays,@NotNull LocalDate validFrom,LocalDate validTo,@NotNull LocalTime windowStart,@NotNull LocalTime windowEnd,@NotBlank String assigneeEmployeeNo,@NotEmpty Set<Long> equipmentIds){}
    record CancelTask(@NotBlank @Size(max=500) String reason){}
    record UpdatePlan(String name,String frequency,Set<Integer> weekdays,LocalDate validFrom,LocalDate validTo,LocalTime windowStart,LocalTime windowEnd,String assigneeEmployeeNo){}
    record PlanView(Long id,String name,String frequency,String assigneeEmployeeNo,int equipmentCount,boolean active){static PlanView from(InspectionPlan p){return new PlanView(p.getId(),p.getName(),p.getFrequency(),p.getAssigneeEmployeeNo(),p.getDevices().size(),p.isActive());}}
    record PlannedTask(LocalDate executeDate,String equipmentCode,String assigneeEmployeeNo,LocalTime windowStart,LocalTime windowEnd){}
    record Preview(Long planId,List<PlannedTask> nextTasks,int taskCount,List<String> conflicts){}
    record PublishResult(Long planId,int created,List<String> failures){}
    record RetryResult(Long planId,LocalDate date,int created,List<FailureView> unresolvedFailures){}
    record FailureView(Long id,Long planId,LocalDate executeDate,String equipmentCode,String reason){static FailureView from(ScheduleFailure f){return new FailureView(f.getId(),f.getPlan().getId(),f.getExecuteDate(),f.getEquipment().getCode(),f.getReason());}}
    record TaskView(Long id,LocalDate executeDate,LocalTime windowStart,LocalTime windowEnd,String assigneeEmployeeNo,String equipmentCode,String equipmentName,String category,String location,String status,boolean systemDelayed,boolean overdue,boolean wasMissed,boolean lateSubmission,String lateReason,String canceledReason,String canceledBy,List<TaskItemView> items){static TaskView from(InspectionTask t){Equipment e=t.getEquipment();return new TaskView(t.getId(),t.getExecuteDate(),t.getWindowStart(),t.getWindowEnd(),t.getAssigneeEmployeeNo(),e.getCode(),e.getName(),e.getCategory().getName(),e.getLocation().getName(),t.getStatus(),t.isSystemDelayed(),t.isOverdueAt(java.time.OffsetDateTime.now(BUSINESS_ZONE)),t.isWasMissed(),t.isLateSubmission(),t.getLateReason(),t.getCanceledReason(),t.getCanceledBy(),t.getItems().stream().map(TaskItemView::from).toList());}}
    record TaskItemView(Long id,String name,String standard,int sortOrder){static TaskItemView from(TaskItemSnapshot i){return new TaskItemView(i.getId(),i.getName(),i.getStandard(),i.getSortOrder());}}
    record PreloadItem(String name,String standard,int sortOrder){}
    record PreloadDevice(String code,String name,String category,String location,String status,String repairStatus,List<PreloadItem> inspectionItems){}
    record PreloadRepair(String ticketNo,String deviceCode,String description,String status){}
    record PreloadView(List<TaskView> tasks,List<PreloadDevice> devices,List<PreloadRepair> repairs,java.time.OffsetDateTime fetchedAt){}
    private String repairStatus(Equipment device){if(!"ENABLED".equals(device.getStatus()))return "DISABLED";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("IN_PROGRESS","PENDING_ACCEPTANCE")))return "REPAIRING";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED")))return "FAULT";return "NORMAL";}
}


