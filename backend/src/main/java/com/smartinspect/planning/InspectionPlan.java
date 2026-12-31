package com.smartinspect.planning;

import com.smartinspect.catalog.Equipment;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
@Entity @Table(name = "inspection_plan")
public class InspectionPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "enterprise_code", nullable = false, length = 64) private String enterpriseCode = "default";
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable = false, length = 20) private String frequency;
    @Column(name = "recurrence_interval", nullable = false) private int recurrenceInterval = 1;
    @Column(name = "weekdays", nullable = false, length = 20) private String weekdays;
    @Column(name = "valid_from", nullable = false) private LocalDate validFrom;
    @Column(name = "valid_to") private LocalDate validTo;
    @Column(name = "window_start", nullable = false) private LocalTime windowStart;
    @Column(name = "window_end", nullable = false) private LocalTime windowEnd;
    @Column(name = "assignee_employee_no", nullable = false, length = 64) private String assigneeEmployeeNo;
    @Column(nullable = false) private boolean active = true;
    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PlanEquipment> devices = new ArrayList<>();
    protected InspectionPlan() {}
    public InspectionPlan(String name, String frequency, String weekdays, LocalDate validFrom, LocalDate validTo, LocalTime windowStart, LocalTime windowEnd, String assigneeEmployeeNo) {
        this.name=name; this.frequency=frequency; this.weekdays=weekdays; this.validFrom=validFrom; this.validTo=validTo; this.windowStart=windowStart; this.windowEnd=windowEnd; this.assigneeEmployeeNo=assigneeEmployeeNo;
    }
    public InspectionPlan(String enterpriseCode, String name, String frequency, String weekdays, LocalDate validFrom, LocalDate validTo, LocalTime windowStart, LocalTime windowEnd, String assigneeEmployeeNo) {
        this(name, frequency, weekdays, validFrom, validTo, windowStart, windowEnd, assigneeEmployeeNo);
        this.enterpriseCode=enterpriseCode;
    }
    public void addDevice(Equipment equipment) { devices.add(new PlanEquipment(this, equipment)); }
    public void setRecurrenceInterval(int interval) { recurrenceInterval = interval; }
    public int getRecurrenceInterval() { return recurrenceInterval; }
    public boolean matches(LocalDate date) {
        if (date.isBefore(validFrom) || (validTo != null && date.isAfter(validTo))) return false;
        long days = java.time.temporal.ChronoUnit.DAYS.between(validFrom, date);
        return switch (frequency) {
            case "DAILY" -> true;
            case "WEEKLY" -> matchesWeekday(date);
            case "INTERVAL_DAYS" -> days % recurrenceInterval == 0;
            case "INTERVAL_WEEKS" -> java.time.temporal.ChronoUnit.WEEKS.between(
                validFrom.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)),
                date.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))) % recurrenceInterval == 0 && matchesWeekday(date);
            default -> false;
        };
    }
    private boolean matchesWeekday(LocalDate date) {
        return java.util.Arrays.stream(weekdays.split(",")).anyMatch(day -> Integer.parseInt(day) == date.getDayOfWeek().getValue());
    }
    public Long getId(){return id;} public String getName(){return name;} public String getFrequency(){return frequency;} public String getWeekdays(){return weekdays;}
    public LocalDate getValidFrom(){return validFrom;} public LocalDate getValidTo(){return validTo;} public LocalTime getWindowStart(){return windowStart;} public LocalTime getWindowEnd(){return windowEnd;}
    public String getAssigneeEmployeeNo(){return assigneeEmployeeNo;} public boolean isActive(){return active;} public List<PlanEquipment> getDevices(){return devices;}
    public void handover(String employee){assigneeEmployeeNo=employee;}
    public void setActive(boolean value){active=value;}
    public void update(String valueName,String valueFrequency,String valueWeekdays,LocalDate valueValidFrom,LocalDate valueValidTo,LocalTime valueWindowStart,LocalTime valueWindowEnd,String valueAssignee){if(valueName!=null&&!valueName.isBlank())name=valueName;if(valueFrequency!=null)frequency=valueFrequency;if(valueWeekdays!=null&&!valueWeekdays.isBlank())weekdays=valueWeekdays;if(valueValidFrom!=null)validFrom=valueValidFrom;if(valueValidTo!=null)validTo=valueValidTo;if(valueWindowStart!=null)windowStart=valueWindowStart;if(valueWindowEnd!=null)windowEnd=valueWindowEnd;if(valueAssignee!=null&&!valueAssignee.isBlank())assigneeEmployeeNo=valueAssignee;}
}
