package com.smartinspect.planning;

import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.InspectionItemRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class ScheduleRunner {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private final InspectionPlanRepository plans;
    private final InspectionTaskRepository tasks;
    private final ScheduleFailureRepository failures;
    private final InspectionItemRepository items;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    ScheduleRunner(InspectionPlanRepository plans, InspectionTaskRepository tasks, ScheduleFailureRepository failures, InspectionItemRepository items,
            org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.plans=plans; this.tasks=tasks; this.failures=failures; this.items=items; this.jdbc=jdbc;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void recoverMissedDates() {
        LocalDate today=LocalDate.now(BUSINESS_ZONE);
        for (String enterprise : enterpriseCodes()) {
            setEnterprise(enterprise);
            for(InspectionPlan plan:plans.findByActiveTrue()) {
                LocalDate last=plan.getValidTo()!=null&&plan.getValidTo().isBefore(today)?plan.getValidTo():today;
                for(LocalDate date=plan.getValidFrom();!date.isAfter(last);date=date.plusDays(1)) generate(plan,date);
            }
        }
    }

    @Scheduled(cron="0 5 0 * * *",zone="Asia/Shanghai")
    @Transactional
    public void generateToday() {
        LocalDate today=LocalDate.now(BUSINESS_ZONE);
        for (String enterprise : enterpriseCodes()) {
            setEnterprise(enterprise);
            for(InspectionPlan plan:plans.findByActiveTrue()) generate(plan,today);
        }
    }

    private void generate(InspectionPlan plan,LocalDate date) {
        if(date.isBefore(plan.getValidFrom())||(plan.getValidTo()!=null&&date.isAfter(plan.getValidTo()))) return;
        boolean matches=switch(plan.getFrequency()){case "DAILY"->true;case "WEEKLY"->java.util.Arrays.stream(plan.getWeekdays().split(",")).anyMatch(d->Integer.parseInt(d)==date.getDayOfWeek().getValue());default->false;};
        if(!matches) return;
        for(PlanEquipment link:plan.getDevices()) {
            Equipment device=link.getEquipment();
            if(tasks.existsByPlanIdAndEquipmentIdAndExecuteDate(plan.getId(),device.getId(),date)) continue;
            List<com.smartinspect.catalog.InspectionItem> standards=items.findByEquipmentIdOrderBySortOrder(device.getId());
            if(!"ENABLED".equals(device.getStatus())||standards.isEmpty()) {
                String reason=!"ENABLED".equals(device.getStatus())?"设备未启用":"设备没有检查项";
                if(!failures.existsByPlanIdAndEquipmentIdAndExecuteDateAndResolvedFalse(plan.getId(),device.getId(),date)) failures.save(new ScheduleFailure(plan,device,date,reason));
                continue;
            }
            InspectionTask task=new InspectionTask(plan,device,date);
            standards.forEach(item->task.addItem(item.getName(),item.getStandard(),item.getSortOrder()));
            if(java.time.LocalDateTime.of(date,plan.getWindowEnd()).isBefore(java.time.LocalDateTime.now(BUSINESS_ZONE))) task.markSystemDelayed();
            tasks.save(task);
        }
    }

    private void setEnterprise(String enterpriseCode) {
        jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, enterpriseCode);
        jdbc.queryForObject("select set_config('smartinspect.system', 'true', true)", String.class);
    }
    private List<String> enterpriseCodes() { return jdbc.queryForList("SELECT code FROM enterprise ORDER BY code", String.class); }
}
