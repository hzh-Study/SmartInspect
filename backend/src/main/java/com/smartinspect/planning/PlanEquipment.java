package com.smartinspect.planning;
import com.smartinspect.catalog.Equipment;
import jakarta.persistence.*;
@Entity @Table(name="plan_equipment", uniqueConstraints=@UniqueConstraint(columnNames={"plan_id","equipment_id"}))
public class PlanEquipment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="plan_id") private InspectionPlan plan;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="equipment_id") private Equipment equipment;
 protected PlanEquipment() {}
 public PlanEquipment(InspectionPlan plan, Equipment equipment){this.plan=plan;this.equipment=equipment;}
 public Long getId(){return id;} public InspectionPlan getPlan(){return plan;} public Equipment getEquipment(){return equipment;}
}
