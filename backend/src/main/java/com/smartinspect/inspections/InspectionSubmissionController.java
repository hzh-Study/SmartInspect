package com.smartinspect.inspections;

import com.smartinspect.planning.InspectionTask;
import com.smartinspect.planning.InspectionTaskRepository;
import com.smartinspect.planning.TaskItemSnapshot;
import com.smartinspect.repairs.RepairOrder;
import com.smartinspect.repairs.RepairOrderRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Transactional
class InspectionSubmissionController {
 private static final ZoneId BUSINESS_ZONE=ZoneId.of("Asia/Shanghai");
 private final InspectionTaskRepository tasks;
 private final InspectionSubmissionRepository submissions;
 private final RepairOrderRepository repairs;
 private final SubmissionItemRepository items; private final InspectionFollowupRepository followups; private final InspectionSubmissionPhotoRepository photos; private final com.smartinspect.repairs.PrivateObjectStorage storage;
 InspectionSubmissionController(InspectionTaskRepository tasks,InspectionSubmissionRepository submissions,RepairOrderRepository repairs,SubmissionItemRepository items,InspectionFollowupRepository followups,InspectionSubmissionPhotoRepository photos,com.smartinspect.repairs.PrivateObjectStorage storage){this.tasks=tasks;this.submissions=submissions;this.repairs=repairs;this.items=items;this.followups=followups;this.photos=photos;this.storage=storage;}

 @PostMapping("/api/tasks/{taskId}/submit") @ResponseStatus(HttpStatus.CREATED)
 SubmissionView submit(@PathVariable Long taskId,@Valid @RequestBody SubmitInspection input,Authentication authentication){
  InspectionTask task=tasks.findForUpdate(taskId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"任务不存在"));
  if(!task.getAssigneeEmployeeNo().equals(authentication.getName())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"只能提交本人任务");
  if(input.clientSubmissionId()!=null&&!input.clientSubmissionId().isBlank()){
   var existing=submissions.findByEmployeeNoAndClientSubmissionId(authentication.getName(),input.clientSubmissionId().trim());
   if(existing.isPresent()){if(!existing.get().getTask().getId().equals(task.getId()))throw new ResponseStatusException(HttpStatus.CONFLICT,"回执标识已被其他任务使用");return SubmissionView.from(existing.get());}
  }
  if(input.verifiedDeviceCode()==null||!input.verifiedDeviceCode().trim().equals(task.getEquipment().getCode()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"设备编号不匹配");
  if(input.verificationMethod()==null||!List.of("SCAN","MANUAL").contains(input.verificationMethod()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择设备核对方式");
  if("MANUAL".equals(input.verificationMethod())&&(input.manualReason()==null||input.manualReason().isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"手输编号须填写原因");
  if(!"PENDING".equals(task.getStatus())&&!("SYSTEM_DELAY".equals(task.getStatus())&&task.isSystemDelayed())) throw new ResponseStatusException(HttpStatus.CONFLICT,"任务当前状态不可提交");
  if(!"ENABLED".equals(task.getEquipment().getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"设备已停用");
  Map<Long,TaskItemSnapshot> expected=task.getItems().stream().collect(Collectors.toMap(TaskItemSnapshot::getId,Function.identity()));
  if(input.items().size()!=expected.size()||input.items().stream().map(ResultItemInput::itemId).distinct().count()!=expected.size()||!expected.keySet().equals(input.items().stream().map(ResultItemInput::itemId).collect(Collectors.toSet()))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请逐项填写全部检查结果");
  for(ResultItemInput result:input.items()){
   if(!result.outcome().equals("NORMAL")&&!result.outcome().equals("ABNORMAL")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"检查结果无效");
   if(result.outcome().equals("ABNORMAL")&&(result.description()==null||result.description().isBlank())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"异常结果须填写描述");
   if(result.outcome().equals("NORMAL")&&result.decision()!=null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"正常项不能选择异常处置");
   if(result.outcome().equals("ABNORMAL")){if(result.decision()==null||!List.of("DEFER","REPORT","LINK").contains(result.decision()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择异常处置");if("DEFER".equals(result.decision())&&(result.decisionReason()==null||result.decisionReason().isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请填写暂不报修原因");if("REPORT".equals(result.decision())&&(result.repairGroup()==null||result.repairGroup().isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择报修分组");if("LINK".equals(result.decision())&&(result.ticketNo()==null||result.ticketNo().isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择关联工单");}
  }
  if(Boolean.TRUE.equals(input.offlineSync())&&!Boolean.TRUE.equals(input.confirmNewRepair())&&input.items().stream().anyMatch(i->"REPORT".equals(i.decision()))){
   var newOrders=repairs.findByEquipmentIdAndStatusIn(task.getEquipment().getId(),List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE"));
   if(!newOrders.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"同步时出现新工单："+String.join("、",newOrders.stream().map(RepairOrder::getTicketNo).toList())+"；可关联已有工单或确认另建");
  }
  OffsetDateTime now=OffsetDateTime.now(BUSINESS_ZONE);
  java.time.LocalDateTime start=java.time.LocalDateTime.of(task.getExecuteDate(),task.getWindowStart());
  java.time.OffsetDateTime startsAt=start.atZone(BUSINESS_ZONE).toOffsetDateTime();
  java.time.OffsetDateTime deadline=java.time.LocalDateTime.of(task.getExecuteDate(),task.getWindowEnd()).atZone(BUSINESS_ZONE).toOffsetDateTime();
  if(now.isBefore(startsAt)) throw new ResponseStatusException(HttpStatus.CONFLICT,"巡检任务尚未开始");
  boolean late=now.isAfter(deadline);
  if(late&&(input.lateReason()==null||input.lateReason().isBlank())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"逾期补交须填写原因");
  if(submissions.findByTaskId(taskId).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"任务已提交");
  InspectionSubmission submission=new InspectionSubmission(task,authentication.getName(),now);
  submission.setVerification(input.verificationMethod(),input.manualReason());
  Map<String,String> groupTickets=new java.util.HashMap<>();
  for(ResultItemInput result:input.items()){TaskItemSnapshot snap=expected.get(result.itemId());String ticket=null;if("LINK".equals(result.decision())){RepairOrder linked=repairs.findForUpdate(result.ticketNo()).filter(r->r.getEquipment().getId().equals(task.getEquipment().getId())&&List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE").contains(r.getStatus())).orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"关联工单已结束或不属于此设备"));if(!linked.getReporterEmployeeNo().equals(authentication.getName()))linked.getFollowers().add(authentication.getName());ticket=linked.getTicketNo();}if("REPORT".equals(result.decision())){ticket=groupTickets.get(result.repairGroup());if(ticket==null){ticket="WO-"+now.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))+"-"+java.util.UUID.randomUUID().toString().substring(0,8).toUpperCase();String description=input.items().stream().filter(i->"REPORT".equals(i.decision())&&result.repairGroup().equals(i.repairGroup())).map(ResultItemInput::description).collect(Collectors.joining("；"));if(description.length()>2000)description=description.substring(0,2000);repairs.save(new RepairOrder(ticket,task.getEquipment(),authentication.getName(),description,null,now));groupTickets.put(result.repairGroup(),ticket);}}submission.addItem(snap.getId(),snap.getName(),snap.getStandard(),result.outcome(),result.description(),result.decision(),result.decisionReason(),ticket);}
  submissions.save(submission);
  if(input.clientSubmissionId()!=null&&!input.clientSubmissionId().isBlank())submission.setClientSubmissionId(input.clientSubmissionId().trim());
  List<String> photoIds=input.photoIds()==null?List.of():input.photoIds();
  if(photoIds.size()>3||photoIds.stream().distinct().count()!=photoIds.size())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"照片最多三张且不得重复");
  for(String photoId:photoIds){InspectionSubmissionPhoto photo=photos.findByTaskIdAndEmployeeNoAndUploadId(taskId,authentication.getName(),photoId).filter(v->!v.isUsed()).orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"照片不存在或已使用"));photo.attach(submission);photos.save(photo);}
  task.complete(late,input.lateReason()); tasks.save(task); return SubmissionView.from(submission);
 }

 @PostMapping(value="/api/tasks/{taskId}/photos",consumes="multipart/form-data")
 java.util.Map<String,String> stagePhoto(@PathVariable Long taskId,@RequestParam String uploadId,@RequestPart("photo") org.springframework.web.multipart.MultipartFile photo,Authentication authentication){
  InspectionTask task=tasks.findForUpdate(taskId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"任务不存在"));
  if(!task.getAssigneeEmployeeNo().equals(authentication.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"只能上传本人任务照片");
  if(!"PENDING".equals(task.getStatus())&&!("SYSTEM_DELAY".equals(task.getStatus())&&task.isSystemDelayed()))throw new ResponseStatusException(HttpStatus.CONFLICT,"任务当前状态不可上传照片");
  if(uploadId.isBlank()||uploadId.length()>100||photo.isEmpty()||photo.getSize()>1_048_576||!List.of("image/jpeg","image/png").contains(photo.getContentType()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"照片格式或大小不符合要求");
  try{byte[] bytes=photo.getBytes();String digest=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));var existing=photos.findByTaskIdAndEmployeeNoAndUploadId(taskId,authentication.getName(),uploadId);if(existing.isPresent()){if(!existing.get().getDigest().equals(digest))throw new ResponseStatusException(HttpStatus.CONFLICT,"照片标识内容不一致");return java.util.Map.of("uploadId",uploadId);}photos.save(new InspectionSubmissionPhoto(task,authentication.getName(),uploadId,digest,storage.store("inspection-submission",photo.getContentType(),bytes)));return java.util.Map.of("uploadId",uploadId);}catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"无法读取照片",e);}
 }

 @GetMapping("/api/inspections/submissions/{submissionId}/photos/{index}")
 org.springframework.http.ResponseEntity<byte[]> submissionPhoto(@PathVariable Long submissionId,@PathVariable int index,Authentication authentication){
  InspectionSubmission submission=submissions.findById(submissionId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"提交不存在"));
  if(!submission.getEmployeeNo().equals(authentication.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  var list=photos.findBySubmissionIdOrderById(submissionId);if(index<0||index>=list.size())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  var bytes=storage.read(list.get(index).getObjectKey());return org.springframework.http.ResponseEntity.ok().contentType(org.springframework.http.MediaType.parseMediaType(bytes.response().contentType())).cacheControl(org.springframework.http.CacheControl.noStore()).body(bytes.asByteArray());
 }

 @GetMapping("/api/equipment/{code}/history")
 List<SubmissionView> history(@PathVariable String code,Authentication authentication){boolean admin=authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"));boolean inspector=authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_INSPECTOR"));if(!admin&&!inspector)throw new ResponseStatusException(HttpStatus.FORBIDDEN);return submissions.historyByEquipmentCode(code).stream().filter(s->admin||s.getEmployeeNo().equals(authentication.getName())).map(SubmissionView::from).toList();}
 record DeferredView(Long taskItemId,String deviceCode,String employeeNo,String description,String decisionReason,boolean followedUp){}
 @GetMapping("/api/admin/inspections/deferred") List<DeferredView> deferred(){return items.findByDecision("DEFER").stream().map(i->new DeferredView(i.getTaskItemSnapshotId(),i.getSubmission().getTask().getEquipment().getCode(),i.getSubmission().getEmployeeNo(),i.getDescription(),i.getDecisionReason(),followups.existsByItemId(i.getId()))).toList();}
 @GetMapping("/api/inspections/mine/deferred") List<DeferredView> myDeferred(Authentication authentication){return items.findByDecisionAndSubmissionEmployeeNo("DEFER",authentication.getName()).stream().map(i->new DeferredView(i.getTaskItemSnapshotId(),i.getSubmission().getTask().getEquipment().getCode(),i.getSubmission().getEmployeeNo(),i.getDescription(),i.getDecisionReason(),followups.existsByItemId(i.getId()))).toList();}
 record FollowupInput(@NotBlank String decision,String ticketNo){}
 record FollowupView(String decision,String ticketNo){}
 @PostMapping("/api/inspections/items/{itemId}/follow-up") @ResponseStatus(HttpStatus.CREATED) FollowupView followUp(@PathVariable Long itemId,@Valid @RequestBody FollowupInput input,Authentication authentication){InspectionSubmissionItem item=items.findForUpdate(itemId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));InspectionSubmission submission=item.getSubmission();if(!submission.getEmployeeNo().equals(authentication.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN);if(!"DEFER".equals(item.getDecision())||followups.existsByItemId(item.getId()))throw new ResponseStatusException(HttpStatus.CONFLICT,"异常不可再次处置");var device=submission.getTask().getEquipment();if(!"ENABLED".equals(device.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"设备已停用");String ticket;if("REPORT".equals(input.decision())){ticket="WO-"+OffsetDateTime.now(BUSINESS_ZONE).format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))+"-"+java.util.UUID.randomUUID().toString().substring(0,8).toUpperCase();repairs.save(new RepairOrder(ticket,device,authentication.getName(),item.getDescription(),null,OffsetDateTime.now(BUSINESS_ZONE)));}else if("LINK".equals(input.decision())&&input.ticketNo()!=null){RepairOrder linked=repairs.findForUpdate(input.ticketNo()).filter(r->r.getEquipment().getId().equals(device.getId())&&List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE").contains(r.getStatus())).orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"关联工单无效"));if(!linked.getReporterEmployeeNo().equals(authentication.getName()))linked.getFollowers().add(authentication.getName());ticket=linked.getTicketNo();}else throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择报修或关联");followups.save(new InspectionFollowup(item,authentication.getName(),input.decision(),ticket));return new FollowupView(input.decision(),ticket);}

 record SubmitInspection(@NotEmpty List<@Valid ResultItemInput> items,@Size(max=500) String lateReason,@Size(max=64) String verifiedDeviceCode,String verificationMethod,@Size(max=500) String manualReason,@Size(max=100) String clientSubmissionId,List<String> photoIds,Boolean offlineSync,Boolean confirmNewRepair){}
 record ResultItemInput(@NotNull Long itemId,@NotBlank String outcome,@Size(max=1000) String description,String decision,@Size(max=1000) String decisionReason,@Size(max=100) String repairGroup,@Size(max=40) String ticketNo){}
 record SubmissionView(Long id,Long taskId,String employeeNo,OffsetDateTime submittedAt,String verificationMethod,String manualReason,List<SubmissionItemView> items){static SubmissionView from(InspectionSubmission s){return new SubmissionView(s.getId(),s.getTask().getId(),s.getEmployeeNo(),s.getSubmittedAt(),s.getVerificationMethod(),s.getManualReason(),s.getItems().stream().map(SubmissionItemView::from).toList());}}
 record SubmissionItemView(Long taskItemId,String name,String standard,String outcome,String description,String decision,String decisionReason,String ticketNo){static SubmissionItemView from(InspectionSubmissionItem i){return new SubmissionItemView(i.getTaskItemSnapshotId(),i.getName(),i.getStandard(),i.getOutcome(),i.getDescription(),i.getDecision(),i.getDecisionReason(),i.getRepairTicketNo());}}
}

