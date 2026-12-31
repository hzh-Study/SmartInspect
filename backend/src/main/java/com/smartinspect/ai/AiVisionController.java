package com.smartinspect.ai;

import com.smartinspect.PlanQuotaService;
import com.smartinspect.RequestTransactionBoundary;
import com.smartinspect.repairs.PrivateObjectStorage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ai/vision")
@org.springframework.validation.annotation.Validated
class AiVisionController {
    private static final long MAX_IMAGE_BYTES=5_242_880;
    private final JdbcTemplate jdbc;private final AiTextProvider provider;private final PrivateObjectStorage storage;private final PlanQuotaService quota;private final RequestTransactionBoundary requestTransactions;
    AiVisionController(JdbcTemplate jdbc,AiTextProvider provider,PrivateObjectStorage storage,PlanQuotaService quota,RequestTransactionBoundary requestTransactions){this.jdbc=jdbc;this.provider=provider;this.storage=storage;this.quota=quota;this.requestTransactions=requestTransactions;}
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
    VisionView inspect(@RequestParam @NotBlank @Size(max=100) String requestId,@RequestParam(defaultValue="") @Size(max=1000) String question,@RequestPart("image") MultipartFile image,Authentication actor){
        if(image.isEmpty()||image.getSize()>MAX_IMAGE_BYTES)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"图片不能为空且不能超过 5 MB");String type=image.getContentType();if(!MediaType.IMAGE_JPEG_VALUE.equals(type)&&!MediaType.IMAGE_PNG_VALUE.equals(type))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"只接受 JPEG 或 PNG 图片");
        try{
            byte[] bytes=image.getBytes();if(!validSignature(bytes,type))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"图片文件内容与格式不一致");String digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            String normalizedQuestion=question.trim();var existing=jdbc.query("SELECT id,image_sha256,model_result,question FROM ai_vision_submission WHERE request_id=? AND employee_no=?",r->r.next()?new Existing(r.getLong(1),r.getString(2),r.getString(3),r.getString(4)):null,requestId,actor.getName());if(existing!=null){if(!existing.digest().equals(digest)||!existing.question().equals(normalizedQuestion))throw new ResponseStatusException(HttpStatus.CONFLICT,"同一请求标识不能用于不同图片或问题");if(existing.modelResult()==null&&provider.visionConfigured()){quota.reserveAiCapacity((String)actor.getDetails(),actor.getName(),"VISION",requestId);runVision(existing.id(),bytes,type,normalizedQuestion);}return view(existing.id(),actor);}
            if(provider.visionConfigured())quota.reserveAiCapacity((String)actor.getDetails(),actor.getName(),"VISION",requestId);
            String key=storage.store("ai-inspection-originals",type,bytes);jdbc.update("INSERT INTO ai_vision_submission(employee_no,request_id,object_key,content_type,image_sha256,question) VALUES (?,?,?,?,?,?)",actor.getName(),requestId,key,type,digest,normalizedQuestion);
            long id=jdbc.queryForObject("SELECT id FROM ai_vision_submission WHERE request_id=? AND employee_no=?",Long.class,requestId,actor.getName());
            if(provider.visionConfigured())runVision(id,bytes,type,normalizedQuestion);
            return view(id,actor);
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException failure){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"无法读取图片",failure);}
    }
    private void runVision(long id,byte[] bytes,String type,String question){try{String result=requestTransactions.withoutRequestTransaction(()->provider.inspectImage(bytes,type,question.trim()));jdbc.update("UPDATE ai_vision_submission SET model_result=?,model_name=? WHERE id=?",result,provider.visionModel(),id);}catch(ResponseStatusException unavailable){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"AI 图片识别暂不可用，请使用相同请求标识重试",unavailable);}}
    @GetMapping("/{id}") VisionView get(@PathVariable long id,Authentication actor){return view(id,actor);}
    @GetMapping(value="/{id}/original") ResponseEntity<byte[]> original(@PathVariable long id,Authentication actor){var file=jdbc.query("SELECT object_key,content_type FROM ai_vision_submission WHERE id=? AND employee_no=?",r->r.next()?new FileRef(r.getString(1),r.getString(2)):null,id,actor.getName());if(file==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"原图不存在");var bytes=storage.read(file.key()).asByteArray();return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL,"private, no-store").contentType(MediaType.parseMediaType(file.type())).body(bytes);}
    @PostMapping("/{id}/review") VisionView review(@PathVariable long id,@RequestBody @jakarta.validation.Valid ReviewInput input,Authentication actor){if(!java.util.List.of("CONFIRMED","DISCARDED").contains(input.decision()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"核对结果无效");if("CONFIRMED".equals(input.decision())&&(input.observations()==null||input.observations().isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"确认前请编辑并填写识别内容");int changed=jdbc.update("UPDATE ai_vision_submission SET review_state=?,confirmed_observations=?,reviewed_at=CURRENT_TIMESTAMP WHERE id=? AND employee_no=?",input.decision(),"CONFIRMED".equals(input.decision())?input.observations().trim():null,id,actor.getName());if(changed==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"识别记录不存在");return view(id,actor);}
    private VisionView view(long id,Authentication actor){return jdbc.query("SELECT id,request_id,question,model_result,model_name,review_state,confirmed_observations,created_at,reviewed_at FROM ai_vision_submission WHERE id=? AND employee_no=?",r->r.next()?new VisionView(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),"/api/ai/vision/"+id+"/original",r.getObject(8,OffsetDateTime.class),r.getObject(9,OffsetDateTime.class)):null,id,actor.getName());}
    private boolean validSignature(byte[] bytes,String type){if(MediaType.IMAGE_PNG_VALUE.equals(type))return bytes.length>=8&&(bytes[0]&255)==137&&bytes[1]==80&&bytes[2]==78&&bytes[3]==71;if(MediaType.IMAGE_JPEG_VALUE.equals(type))return bytes.length>=3&&(bytes[0]&255)==255&&(bytes[1]&255)==216&&(bytes[2]&255)==255;return false;}
    record Existing(long id,String digest,String modelResult,String question){}record FileRef(String key,String type){}
    record VisionView(long id,String requestId,String question,String modelResult,String model,String reviewState,String confirmedObservations,String originalUrl,OffsetDateTime createdAt,OffsetDateTime reviewedAt){}
    record ReviewInput(@NotBlank String decision,@Size(max=4000) String observations){}
}
