package com.smartinspect.demo;

import com.smartinspect.auth.AppUser;
import com.smartinspect.auth.AppUserRepository;
import com.smartinspect.auth.Role;
import com.smartinspect.catalog.DeviceCategory;
import com.smartinspect.catalog.DeviceCategoryRepository;
import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import com.smartinspect.catalog.FacilityLocation;
import com.smartinspect.catalog.FacilityLocationRepository;
import com.smartinspect.catalog.InspectionItem;
import com.smartinspect.catalog.InspectionItemRepository;
import com.smartinspect.planning.InspectionPlan;
import com.smartinspect.planning.InspectionPlanRepository;
import com.smartinspect.planning.InspectionTask;
import com.smartinspect.planning.InspectionTaskRepository;
import com.smartinspect.repairs.RepairOrder;
import com.smartinspect.repairs.RepairOrderRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/admin/demo")
class DemoDataController {
 private static final String CONFIRM="RESET_SMARTINSPECT_DEMO";
 private final AppUserRepository users; private final PasswordEncoder encoder; private final DeviceCategoryRepository categories; private final FacilityLocationRepository locations; private final EquipmentRepository equipment; private final InspectionItemRepository items; private final InspectionPlanRepository plans; private final InspectionTaskRepository tasks; private final RepairOrderRepository repairs; private final JdbcTemplate jdbc;
 DemoDataController(AppUserRepository users,PasswordEncoder encoder,DeviceCategoryRepository categories,FacilityLocationRepository locations,EquipmentRepository equipment,InspectionItemRepository items,InspectionPlanRepository plans,InspectionTaskRepository tasks,RepairOrderRepository repairs,JdbcTemplate jdbc){this.users=users;this.encoder=encoder;this.categories=categories;this.locations=locations;this.equipment=equipment;this.items=items;this.plans=plans;this.tasks=tasks;this.repairs=repairs;this.jdbc=jdbc;}

 @PostMapping("/seed") @Transactional Map<String,Object> seed(){
  AppUser inspector=user("demo-inspector","演示巡检员",Set.of(Role.EMPLOYEE,Role.INSPECTOR));
  AppUser technician=user("demo-technician","演示维修工",Set.of(Role.EMPLOYEE,Role.TECHNICIAN));
  DeviceCategory category=categories.findAll().stream().filter(c->"演示设备分类".equals(c.getName())).findFirst().orElseGet(()->categories.save(new DeviceCategory("演示设备分类")));
  FacilityLocation location=locations.findAll().stream().filter(l->"地下车库 B2".equals(l.getName())).findFirst().orElseGet(()->locations.save(new FacilityLocation("地下车库 B2",null)));
  Equipment device=equipment.findByCode("DEMO-PUMP-001").orElseGet(()->equipment.save(new Equipment("DEMO-PUMP-001","B2 排水泵",category,location)));
  if(device.getOwnerEmployeeNo()==null){device.setOwnerEmployeeNo(inspector.getEmployeeNo());equipment.save(device);}
  if(items.findByEquipmentIdOrderBySortOrder(device.getId()).isEmpty())items.save(new InspectionItem(device,"运行声音","无异响，压力表在绿区",1));
  LocalDate today=LocalDate.now(ZoneId.of("Asia/Shanghai"));
  InspectionPlan plan=plans.findAll().stream().filter(p->"演示每日巡检".equals(p.getName())).findFirst().orElseGet(()->{var p=new InspectionPlan("演示每日巡检","DAILY","1,2,3,4,5,6,7",today.minusDays(1),null,LocalTime.of(8,0),LocalTime.of(17,0),inspector.getEmployeeNo());p.addDevice(device);return plans.save(p);});
  seedTask(plan,device,today,items.findByEquipmentIdOrderBySortOrder(device.getId()),false);
  seedTask(plan,device,today.minusDays(1),items.findByEquipmentIdOrderBySortOrder(device.getId()),true);
  if(repairs.findByTicketNo("DEMO-WO-001").isEmpty())repairs.save(new RepairOrder("DEMO-WO-001",device,inspector.getEmployeeNo(),"演示：排水泵压力波动",null,OffsetDateTime.now(ZoneId.of("Asia/Shanghai"))));
  return Map.of("inspector",inspector.getEmployeeNo(),"technician",technician.getEmployeeNo(),"equipment",device.getCode(),"plan",plan.getId());
 }

 @PostMapping("/reset") @Transactional Map<String,Object> reset(@RequestBody ResetInput input){
  if(input==null||!CONFIRM.equals(input.confirm()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请输入确认标识 "+CONFIRM);
  for(String table:java.util.List.of("inspection_submission_photo","inspection_followup","inspection_submission_item","inspection_submission","repair_work_photo","staged_work_photo","repair_event","repair_update","repair_follower","repair_work","repair_order","task_item_snapshot","inspection_task","schedule_failure","plan_equipment","inspection_plan","inspection_item","equipment","device_category","facility_location","account_audit"))jdbc.execute("DELETE FROM "+table);
  Map<String,Object> result=new LinkedHashMap<>();result.put("reset",true);result.put("preservedAccounts",users.count());return result;
 }
 private AppUser user(String no,String name,Set<Role> roles){return users.findByEmployeeNo(no).orElseGet(()->users.save(new AppUser(no,name,encoder.encode("Demo-Password-2026!"),roles)));}
 private void seedTask(InspectionPlan plan,Equipment device,LocalDate date,java.util.List<InspectionItem> standards,boolean completed){if(tasks.existsByPlanIdAndEquipmentIdAndExecuteDate(plan.getId(),device.getId(),date))return;InspectionTask task=new InspectionTask(plan,device,date);standards.forEach(i->task.addItem(i.getName(),i.getStandard(),i.getSortOrder()));if(completed)task.complete(true,"演示补交样例");tasks.save(task);}
 record ResetInput(String confirm){}
}
