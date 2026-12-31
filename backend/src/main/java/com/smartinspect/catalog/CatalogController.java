package com.smartinspect.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import com.smartinspect.repairs.RepairOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Transactional
class CatalogController {
    private final FacilityLocationRepository locations;
    private final DeviceCategoryRepository categories;
    private final EquipmentRepository equipment;
    private final InspectionItemRepository inspectionItems;
    private final RepairOrderRepository repairs;
    private final com.smartinspect.planning.InspectionTaskRepository tasks;
    private final com.smartinspect.auth.AppUserRepository users;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final com.smartinspect.repairs.PrivateObjectStorage storage;
    private final com.smartinspect.PlanQuotaService quota;

    CatalogController(FacilityLocationRepository locations, DeviceCategoryRepository categories,
            EquipmentRepository equipment, InspectionItemRepository inspectionItems, RepairOrderRepository repairs,com.smartinspect.planning.InspectionTaskRepository tasks,com.smartinspect.auth.AppUserRepository users,org.springframework.jdbc.core.JdbcTemplate jdbc,com.smartinspect.repairs.PrivateObjectStorage storage,com.smartinspect.PlanQuotaService quota) {
        this.locations = locations; this.categories = categories; this.equipment = equipment; this.inspectionItems = inspectionItems; this.repairs=repairs; this.tasks=tasks; this.users=users;this.jdbc=jdbc;this.storage=storage;this.quota=quota;
    }

    @GetMapping("/api/admin/locations")
    List<LocationView> locations(org.springframework.security.core.Authentication actor) { return locationsFor((String) actor.getDetails()).stream().map(LocationView::from).toList(); }
    @PostMapping("/api/admin/locations") @ResponseStatus(HttpStatus.CREATED)
    LocationView createLocation(@Valid @RequestBody CreateLocation input, org.springframework.security.core.Authentication actor) {
        String enterprise = (String) actor.getDetails();
        FacilityLocation parent = input.parentId() == null ? null : locations.findByIdAndEnterpriseCode(input.parentId(), enterprise)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "上级位置不存在"));
        jdbc.queryForObject("select set_config('smartinspect.location_create', 'true', true)",String.class);
        FacilityLocation created=locations.saveAndFlush(new FacilityLocation(enterprise,input.name(), parent));
        jdbc.queryForObject("select set_config('smartinspect.location_create', 'false', true)",String.class);
        return LocationView.from(created);
    }

    @GetMapping("/api/admin/categories")
    List<CategoryView> categories() { return categories.findAll().stream().map(CategoryView::from).toList(); }
    @PostMapping("/api/admin/categories") @ResponseStatus(HttpStatus.CREATED)
    CategoryView createCategory(@Valid @RequestBody CreateCategory input, org.springframework.security.core.Authentication actor) {
        if (categories.existsByNameAndEnterpriseCode(input.name(), (String) actor.getDetails())) throw new ResponseStatusException(HttpStatus.CONFLICT, "分类已存在");
        return CategoryView.from(categories.save(new DeviceCategory(input.name())));
    }

    @GetMapping("/api/admin/equipment")
    List<EquipmentView> equipment() { return equipment.findAll().stream().map(v->EquipmentView.from(v,repairStatus(v))).toList(); }
    @GetMapping("/api/admin/equipment/search")
    List<EquipmentView> searchEquipment(@RequestParam(required=false) String q,@RequestParam(required=false) Long categoryId,@RequestParam(required=false) Long locationId,@RequestParam(required=false) String status,@RequestParam(required=false) String ownerEmployeeNo, org.springframework.security.core.Authentication actor){
        String needle=q==null?"":q.trim().toLowerCase();
        String enterprise = (String) actor.getDetails();
        java.util.Set<Long> locationIds=new java.util.HashSet<>();
        if(locationId!=null){locationIds.add(locationId);boolean changed=true;while(changed){changed=false;for(FacilityLocation location:locationsFor(enterprise))if(location.getParent()!=null&&locationIds.contains(location.getParent().getId())&&locationIds.add(location.getId()))changed=true;}}
        return equipment.findAll().stream().filter(device->{
            if(categoryId!=null&&!device.getCategory().getId().equals(categoryId))return false;
            if(locationId!=null&&!locationIds.contains(device.getLocation().getId()))return false;
            if(status!=null&&!status.isBlank()&&!device.getStatus().equalsIgnoreCase(status))return false;
            if(ownerEmployeeNo!=null&&!ownerEmployeeNo.isBlank()&&!ownerEmployeeNo.equals(device.getOwnerEmployeeNo()))return false;
            if(needle.isEmpty())return true;
            return (device.getCode()+" "+device.getName()+" "+device.getCategory().getName()+" "+device.getLocation().getName()).toLowerCase().contains(needle);
        }).map(device->EquipmentView.from(device,repairStatus(device))).toList();
    }

    @GetMapping("/api/admin/equipment/{equipmentId}/label")
    LabelView label(@PathVariable Long equipmentId){
        Equipment device=requireEquipment(equipmentId);
        return new LabelView(device.getCode(),device.getName(),device.getCategory().getName(),device.getLocation().getName(),"SMARTINSPECT:"+device.getCode());
    }

    @DeleteMapping("/api/admin/categories/{categoryId}")
    java.util.Map<String,Object> deleteCategory(@PathVariable Long categoryId){
        if(equipment.findAll().stream().anyMatch(device->device.getCategory().getId().equals(categoryId)))throw new ResponseStatusException(HttpStatus.CONFLICT,"分类仍被设备引用");
        categories.deleteById(categoryId);return java.util.Map.of("deleted",true);
    }

    @DeleteMapping("/api/admin/locations/{locationId}")
    java.util.Map<String,Object> deleteLocation(@PathVariable Long locationId, org.springframework.security.core.Authentication actor){
        String enterprise = (String) actor.getDetails();
        FacilityLocation target = locations.findByIdAndEnterpriseCode(locationId, enterprise)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "位置不存在"));
        java.util.Set<Long> blocked=new java.util.HashSet<>();blocked.add(target.getId());boolean changed=true;while(changed){changed=false;for(FacilityLocation child:locationsFor(enterprise))if(child.getParent()!=null&&blocked.contains(child.getParent().getId())&&blocked.add(child.getId()))changed=true;}
        if(equipment.findAll().stream().anyMatch(device->blocked.contains(device.getLocation().getId()))||locationsFor(enterprise).stream().anyMatch(location->location.getParent()!=null&&blocked.contains(location.getParent().getId())))throw new ResponseStatusException(HttpStatus.CONFLICT,"位置仍被设备或下级位置引用");
        locations.deleteById(locationId);return java.util.Map.of("deleted",true);
    }

    @PostMapping("/api/admin/equipment") @ResponseStatus(HttpStatus.CREATED)
    EquipmentView createEquipment(@Valid @RequestBody CreateEquipment input, org.springframework.security.core.Authentication actor) {
        String enterprise = (String) actor.getDetails();
        quota.requireDeviceCapacity(enterprise);
        if (equipment.existsByCode(input.code())) throw new ResponseStatusException(HttpStatus.CONFLICT, "设备编号已存在");
        DeviceCategory category = categories.findById(input.categoryId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "设备分类不存在"));
        FacilityLocation location = locations.findByIdAndEnterpriseCode(input.locationId(), enterprise).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "设备位置不存在"));
        users.findByEnterpriseCodeAndEmployeeNo(enterprise, input.ownerEmployeeNo()).filter(com.smartinspect.auth.AppUser::isEnabled).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"责任人不存在或已停用"));Equipment created=new Equipment(input.code(), input.name(), category, location);created.setOwnerEmployeeNo(input.ownerEmployeeNo());equipment.save(created); return EquipmentView.from(created,repairStatus(created));
    }

    @GetMapping("/api/admin/equipment/{equipmentId}/disable-impact")
    DisableImpact disableImpact(@PathVariable Long equipmentId) {
        Equipment device=requireEquipment(equipmentId);
        java.time.OffsetDateTime now=java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"));
        var pending=tasks.findByEquipmentIdAndStatusIn(device.getId(),List.of("PENDING","SYSTEM_DELAY"));
        var future=pending.stream().filter(t->!t.isOverdueAt(now)).map(TaskImpact::from).toList();
        var overdue=pending.stream().filter(t->t.isOverdueAt(now)).map(TaskImpact::from).toList();
        var open=repairs.findByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE"));
        return new DisableImpact(future,overdue,open.stream().map(r->r.getTicketNo()).toList());
    }

    @PostMapping("/api/admin/equipment/{equipmentId}/disable")
    EquipmentView disable(@PathVariable Long equipmentId,@Valid @RequestBody DisableEquipment input,java.security.Principal actor) {
        Equipment device=requireEquipment(equipmentId);
        if(!"ENABLED".equals(device.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"设备当前不可停用");
        java.time.OffsetDateTime now=java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Shanghai"));
        for(com.smartinspect.planning.InspectionTask task:tasks.findByEquipmentIdAndStatusIn(device.getId(),List.of("PENDING","SYSTEM_DELAY"))) {
            if(!task.isOverdueAt(now)) task.cancel("设备停用："+input.reason().trim(),actor.getName());
        }
        String previousRepairStatus=repairStatus(device);
        device.disable();
        recordStatus(device,previousRepairStatus,"DISABLED",actor.getName(),input.reason().trim());
        return EquipmentView.from(device,repairStatus(device));
    }

    @PostMapping("/api/admin/equipment/{equipmentId}/enable")
    EquipmentView enable(@PathVariable Long equipmentId,java.security.Principal actor) {
        Equipment device=requireEquipment(equipmentId);
        if(!"DISABLED".equals(device.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"设备当前不可恢复");
        device.enable();
        recordStatus(device,"DISABLED",repairStatus(device),actor.getName(),"恢复启用");
        return EquipmentView.from(device,repairStatus(device));
    }

    @PostMapping("/api/admin/equipment/{equipmentId}/archive")
    EquipmentView archive(@PathVariable Long equipmentId,java.security.Principal actor) {
        Equipment device=requireEquipment(equipmentId);
        if(!"DISABLED".equals(device.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"请先停用设备");
        if(!repairs.findByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE")).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"存在未结束工单，不能归档");
        }
        device.archive();
        recordStatus(device,"DISABLED","ARCHIVED",actor.getName(),"归档");
        return EquipmentView.from(device,repairStatus(device));
    }

    @PostMapping("/api/admin/equipment/{equipmentId}/scrap")
    EquipmentView scrap(@PathVariable Long equipmentId,@Valid @RequestBody DisableEquipment input,java.security.Principal actor){
        Equipment device=requireEquipment(equipmentId);
        if(!"DISABLED".equals(device.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"请先停用设备");
        if(!repairs.findByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE")).isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"存在未结束工单，不能报废");
        device.scrap();recordStatus(device,"DISABLED","SCRAPPED",actor.getName(),input.reason().trim());
        return EquipmentView.from(device,repairStatus(device));
    }

    private void recordStatus(Equipment device,String before,String after,String actor,String reason){jdbc.update("INSERT INTO equipment_status_event(equipment_id,previous_status,new_status,actor_employee_no,reason) VALUES (?,?,?,?,?)",device.getId(),before,after,actor,reason);}
    @GetMapping("/api/admin/equipment/{equipmentId}/status-history")
    List<StatusEvent> statusHistory(@PathVariable Long equipmentId){requireEquipment(equipmentId);return jdbc.query("SELECT previous_status,new_status,actor_employee_no,reason,created_at FROM equipment_status_event WHERE equipment_id=? ORDER BY created_at DESC,id DESC",(rs,row)->new StatusEvent(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getObject(5,java.time.OffsetDateTime.class)),equipmentId);}
    record StatusEvent(String previousStatus,String newStatus,String actor,String reason,java.time.OffsetDateTime createdAt){}

    @GetMapping("/api/admin/equipment/{equipmentId}/warranty")
    WarrantyView warranty(@PathVariable Long equipmentId){return WarrantyView.from(requireEquipment(equipmentId));}
    @PutMapping("/api/admin/equipment/{equipmentId}/warranty")
    WarrantyView updateWarranty(@PathVariable Long equipmentId,@Valid @RequestBody WarrantyInput input){Equipment device=requireEquipment(equipmentId);device.updateWarranty(input.provider(),input.expiresOn(),input.notes());return WarrantyView.from(device);}
    record WarrantyInput(@Size(max=160) String provider,java.time.LocalDate expiresOn,@Size(max=1000) String notes){}
    record WarrantyView(String provider,java.time.LocalDate expiresOn,String notes){static WarrantyView from(Equipment e){return new WarrantyView(e.getWarrantyProvider(),e.getWarrantyExpiresOn(),e.getWarrantyNotes());}}

    @PostMapping(value="/api/admin/equipment/{equipmentId}/attachments",consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED)
    AttachmentView uploadAttachment(@PathVariable Long equipmentId,@RequestParam String kind,@RequestPart("file") org.springframework.web.multipart.MultipartFile file,java.security.Principal actor) throws java.io.IOException {
        requireEquipment(equipmentId);
        if(!List.of("MANUAL","DRAWING","OTHER").contains(kind)||file.isEmpty()||file.getSize()>1_048_576||!List.of("application/pdf","image/png","image/jpeg").contains(file.getContentType()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"附件类型或大小不符合要求");
        String name=org.springframework.util.StringUtils.cleanPath(file.getOriginalFilename()==null?"attachment":file.getOriginalFilename()).replace('\\','/');name=name.substring(name.lastIndexOf('/')+1);
        if(name.isBlank()||name.length()>200)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"文件名无效");
        String key=storage.store("equipment-attachments",file.getContentType(),file.getBytes());
        return jdbc.queryForObject("INSERT INTO equipment_attachment(equipment_id,kind,name,content_type,object_key,uploaded_by) VALUES (?,?,?,?,?,?) RETURNING id,kind,name,uploaded_by,uploaded_at",(rs,row)->new AttachmentView(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getObject(5,java.time.OffsetDateTime.class)),equipmentId,kind,name,file.getContentType(),key,actor.getName());
    }
    @GetMapping("/api/admin/equipment/{equipmentId}/attachments")
    List<AttachmentView> attachments(@PathVariable Long equipmentId){requireEquipment(equipmentId);return jdbc.query("SELECT id,kind,name,uploaded_by,uploaded_at FROM equipment_attachment WHERE equipment_id=? ORDER BY id DESC",(rs,row)->new AttachmentView(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getObject(5,java.time.OffsetDateTime.class)),equipmentId);}
    @GetMapping("/api/admin/equipment/{equipmentId}/attachments/{attachmentId}")
    org.springframework.http.ResponseEntity<byte[]> attachment(@PathVariable Long equipmentId,@PathVariable Long attachmentId){requireEquipment(equipmentId);var rows=jdbc.query("SELECT object_key,content_type FROM equipment_attachment WHERE equipment_id=? AND id=?",(rs,row)->new String[]{rs.getString(1),rs.getString(2)},equipmentId,attachmentId);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);return org.springframework.http.ResponseEntity.ok().contentType(org.springframework.http.MediaType.parseMediaType(rows.getFirst()[1])).header("Content-Disposition","attachment").cacheControl(org.springframework.http.CacheControl.noStore()).body(storage.read(rows.getFirst()[0]).asByteArray());}
    record AttachmentView(long id,String kind,String name,String uploadedBy,java.time.OffsetDateTime uploadedAt){}

    @GetMapping("/api/admin/equipment/{equipmentId}/inspection-items")
    List<InspectionItemView> inspectionItems(@PathVariable Long equipmentId) {
        requireEquipment(equipmentId);
        return inspectionItems.findByEquipmentIdOrderBySortOrder(equipmentId).stream().map(InspectionItemView::from).toList();
    }
    @PostMapping("/api/admin/equipment/{equipmentId}/inspection-items") @ResponseStatus(HttpStatus.CREATED)
    InspectionItemView createInspectionItem(@PathVariable Long equipmentId, @Valid @RequestBody CreateInspectionItem input) {
        Equipment device = requireEquipment(equipmentId);
        return InspectionItemView.from(inspectionItems.save(new InspectionItem(device, input.name(), input.standard(), input.sortOrder())));
    }

    @GetMapping("/api/equipment/lookup")
    DeviceCard lookup(@RequestParam @NotBlank String code) {
        Equipment device = equipment.findByCode(code).filter(value -> "ENABLED".equals(value.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "未找到启用的设备"));
        List<InspectionItemView> items = inspectionItems.findByEquipmentIdOrderBySortOrder(device.getId()).stream().map(InspectionItemView::from).toList();
        return new DeviceCard(device.getCode(), device.getName(), device.getCategory().getName(), device.getLocation().getName(), device.getStatus(), repairStatus(device), items);
    }
    private String repairStatus(Equipment device){if(!"ENABLED".equals(device.getStatus()))return "DISABLED";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("IN_PROGRESS","PENDING_ACCEPTANCE")))return "REPAIRING";if(repairs.existsByEquipmentIdAndStatusIn(device.getId(),List.of("NEW","ASSIGNED")))return "FAULT";return "NORMAL";}
    private List<FacilityLocation> locationsFor(String enterprise) { return locations.findAllByEnterpriseCode(enterprise); }

    private Equipment requireEquipment(Long id) {
        return equipment.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "设备不存在"));
    }

    record CreateLocation(@NotBlank @Size(max = 120) String name, Long parentId) {}
    record LocationView(Long id, String name, Long parentId, String parentName) {
        static LocationView from(FacilityLocation v) { return new LocationView(v.getId(), v.getName(), v.getParent() == null ? null : v.getParent().getId(), v.getParent() == null ? null : v.getParent().getName()); }
    }
    record CreateCategory(@NotBlank @Size(max = 100) String name) {}
    record CategoryView(Long id, String name) { static CategoryView from(DeviceCategory v) { return new CategoryView(v.getId(), v.getName()); } }
    record CreateEquipment(@NotBlank @Size(max = 64) String code, @NotBlank @Size(max = 160) String name, @NotNull Long categoryId, @NotNull Long locationId,@NotBlank @Size(max=64) String ownerEmployeeNo) {}
    record EquipmentView(Long id, String code, String name, String category, String location, String status, String repairStatus,String ownerEmployeeNo) {
        static EquipmentView from(Equipment v,String repairStatus) { return new EquipmentView(v.getId(), v.getCode(), v.getName(), v.getCategory().getName(), v.getLocation().getName(), v.getStatus(),repairStatus,v.getOwnerEmployeeNo()); }
    }
    record DisableEquipment(@NotBlank @Size(max=1000) String reason) {}
    record TaskImpact(Long id, java.time.LocalDate executeDate, java.time.LocalTime windowEnd, String status) {
        static TaskImpact from(com.smartinspect.planning.InspectionTask task) { return new TaskImpact(task.getId(),task.getExecuteDate(),task.getWindowEnd(),task.getStatus()); }
    }
    record DisableImpact(List<TaskImpact> futureTasks,List<TaskImpact> overdueTasks,List<String> openRepairTickets) {}
    record LabelView(String code,String name,String category,String location,String qrPayload){}
    record CreateInspectionItem(@NotBlank @Size(max = 160) String name, @NotBlank @Size(max = 500) String standard, int sortOrder) {}
    record InspectionItemView(Long id, String name, String standard, int sortOrder) {
        static InspectionItemView from(InspectionItem v) { return new InspectionItemView(v.getId(), v.getName(), v.getStandard(), v.getSortOrder()); }
    }
    record DeviceCard(String code, String name, String category, String location, String status, String repairStatus,List<InspectionItemView> inspectionItems) {}
}
