package com.smartinspect.repairs;

import com.smartinspect.catalog.Equipment;
import com.smartinspect.catalog.EquipmentRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/repairs")
@Transactional
@Validated
class RepairOrderController {
 private static final ZoneId BUSINESS_ZONE=ZoneId.of("Asia/Shanghai");
 private static final long MAX_PHOTO_BYTES=1_048_576;
 private final RepairOrderRepository repairs; private final EquipmentRepository equipment; private final PrivateObjectStorage storage; private final RepairUpdateRepository updates; private final RepairEventRepository events;
 RepairOrderController(RepairOrderRepository repairs,EquipmentRepository equipment,PrivateObjectStorage storage,RepairUpdateRepository updates,RepairEventRepository events){this.repairs=repairs;this.equipment=equipment;this.storage=storage;this.updates=updates;this.events=events;}

 @PostMapping(consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED)
 RepairView create(@RequestParam @NotBlank String deviceCode,@RequestParam @NotBlank @Size(max=2000) String description,
                   @RequestPart("photo") MultipartFile photo,Authentication authentication){
  deviceCode=deviceCode.trim(); description=description.trim();
  if(description.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请填写故障描述");
  Equipment device=equipment.findByCode(deviceCode).filter(e->"ENABLED".equals(e.getStatus())).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"设备不存在或未启用"));
  if(photo.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请添加故障照片");
  if(photo.getSize()>MAX_PHOTO_BYTES)throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"压缩后的照片不能超过 1 MB");
  String contentType=photo.getContentType(); if(!"image/jpeg".equals(contentType)&&!"image/png".equals(contentType))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"只接受 JPEG 或 PNG 图片");
  try{
   String key=storage.store("repairs",contentType,photo.getBytes());
   String ticket="WO-"+OffsetDateTime.now(BUSINESS_ZONE).format(DateTimeFormatter.ofPattern("yyyyMMdd"))+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();
   RepairOrder order=repairs.save(new RepairOrder(ticket,device,authentication.getName(),description,key,OffsetDateTime.now(BUSINESS_ZONE)));
   events.save(new RepairEvent(order,authentication.getName(),"CREATED","新报修已受理"));
   return RepairView.from(order,authentication.getName());
  }catch(java.io.IOException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"无法读取照片",e);}
 }

 record CreateRequest(@NotBlank String deviceCode,@NotBlank @Size(max=2000) String description){}
 record ReworkRequest(@NotBlank @Size(max=2000) String description){}
 @PostMapping("/{ticketNo}/rework") @ResponseStatus(HttpStatus.CREATED) RepairView rework(@PathVariable String ticketNo,@RequestBody @jakarta.validation.Valid ReworkRequest request,Authentication actor){RepairOrder original=relatedOrder(ticketNo,actor.getName());if(!"COMPLETED".equals(original.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"仅已完成工单可发起返修");if(!"ENABLED".equals(original.getEquipment().getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"设备未启用");String ticket="WO-"+OffsetDateTime.now(BUSINESS_ZONE).format(DateTimeFormatter.ofPattern("yyyyMMdd"))+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();RepairOrder next=new RepairOrder(ticket,original.getEquipment(),actor.getName(),request.description().trim(),null,OffsetDateTime.now(BUSINESS_ZONE));next.setOriginalTicketNo(original.getTicketNo());repairs.save(next);events.save(new RepairEvent(next,actor.getName(),"CREATED","返修单已受理；原单 "+original.getTicketNo()));return RepairView.from(next,actor.getName());}
 @PostMapping(consumes="application/json") @ResponseStatus(HttpStatus.CREATED) RepairView createWithoutPhoto(@RequestBody @jakarta.validation.Valid CreateRequest request,Authentication authentication){Equipment device=equipment.findByCode(request.deviceCode().trim()).filter(e->"ENABLED".equals(e.getStatus())).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"设备不存在或未启用"));String ticket="WO-"+OffsetDateTime.now(BUSINESS_ZONE).format(DateTimeFormatter.ofPattern("yyyyMMdd"))+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();RepairOrder order=repairs.save(new RepairOrder(ticket,device,authentication.getName(),request.description().trim(),null,OffsetDateTime.now(BUSINESS_ZONE)));events.save(new RepairEvent(order,authentication.getName(),"CREATED","新报修已受理"));return RepairView.from(order,authentication.getName());}
 @GetMapping("/open-summary") List<OpenSummary> openSummary(@RequestParam @NotBlank String deviceCode){return repairs.findByEquipmentCodeAndStatusInOrderByCreatedAtDesc(deviceCode.trim(),List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE")).stream().map(order->new OpenSummary(order.getTicketNo(),order.getDescription(),order.getStatus())).toList();}
 record OpenSummary(String ticketNo,String description,String status){}
 @PostMapping("/{ticketNo}/follow") RepairView follow(@PathVariable String ticketNo,Authentication authentication){RepairOrder order=repairs.findByTicketNo(ticketNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"工单不存在"));if(!List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE").contains(order.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"工单已结束");if(!order.getReporterEmployeeNo().equals(authentication.getName()))order.getFollowers().add(authentication.getName());return RepairView.from(order,authentication.getName());}
 @GetMapping("/mine") List<RepairView> mine(Authentication authentication){return repairs.findRelated(authentication.getName()).stream().map(order->RepairView.from(order,authentication.getName())).toList();}
 private RepairOrder relatedOrder(String ticketNo,String employee){RepairOrder order=repairs.findByTicketNo(ticketNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"工单不存在"));if(!order.getReporterEmployeeNo().equals(employee)&&!order.getFollowers().contains(employee))throw new ResponseStatusException(HttpStatus.FORBIDDEN);return order;}
 record UpdateRequest(@NotBlank @Size(max=2000) String description){}
 record UpdateView(String employeeNo,String description,OffsetDateTime createdAt){static UpdateView from(RepairUpdate update){return new UpdateView(update.getEmployeeNo(),update.getDescription(),update.getCreatedAt());}}
 @PostMapping("/{ticketNo}/updates") @ResponseStatus(HttpStatus.CREATED) UpdateView addUpdate(@PathVariable String ticketNo,@RequestBody @jakarta.validation.Valid UpdateRequest request,Authentication authentication){RepairOrder order=relatedOrder(ticketNo,authentication.getName());if(!List.of("NEW","ASSIGNED","IN_PROGRESS","PENDING_ACCEPTANCE").contains(order.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"工单已结束");return UpdateView.from(updates.save(new RepairUpdate(order,authentication.getName(),request.description().trim(),OffsetDateTime.now(BUSINESS_ZONE))));}
 @GetMapping("/{ticketNo}/updates") List<UpdateView> listUpdates(@PathVariable String ticketNo,Authentication authentication){RepairOrder order=relatedOrder(ticketNo,authentication.getName());return updates.findByRepairIdOrderByCreatedAtAsc(order.getId()).stream().map(UpdateView::from).toList();}
 @GetMapping("/{ticketNo}/photo")
 org.springframework.http.ResponseEntity<byte[]> photo(@PathVariable String ticketNo,Authentication authentication){
  RepairOrder order=relatedOrder(ticketNo,authentication.getName());
  if(order.getPhotoKey()==null||order.getPhotoKey().isBlank())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"该工单没有照片");
  var bytes=storage.read(order.getPhotoKey());
  return org.springframework.http.ResponseEntity.ok().contentType(org.springframework.http.MediaType.parseMediaType(bytes.response().contentType())).cacheControl(org.springframework.http.CacheControl.noStore()).body(bytes.asByteArray());
 }
 @GetMapping("/{ticketNo}") RepairView detail(@PathVariable String ticketNo,Authentication authentication){RepairOrder order=repairs.findByTicketNo(ticketNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"工单不存在"));if(!order.getReporterEmployeeNo().equals(authentication.getName())&&!order.getFollowers().contains(authentication.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN);return RepairView.from(order,authentication.getName());}
 record RepairView(String ticketNo,String deviceCode,String deviceName,String description,String status,OffsetDateTime createdAt,String relationship,long version,Integer ratingScore,String ratingComment,String originalTicketNo){static RepairView from(RepairOrder order,String employee){return new RepairView(order.getTicketNo(),order.getEquipment().getCode(),order.getEquipment().getName(),order.getDescription(),order.getStatus(),order.getCreatedAt(),order.getReporterEmployeeNo().equals(employee)?"REPORTED":"FOLLOWING",order.getVersion(),order.getRatingScore(),order.getRatingComment(),order.getOriginalTicketNo());}}
}
