package com.smartinspect.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/org/api-credentials")
@Transactional
class ApiCredentialController {
    private static final Set<String> SCOPES=Set.of("EQUIPMENT_READ","INSPECTION_READ","REPAIR_READ","REPORT_READ");
    private final JdbcTemplate jdbc;private final SecureRandom random=new SecureRandom();
    ApiCredentialController(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @GetMapping List<CredentialView> list(Authentication actor){return jdbc.query("SELECT id,label,scopes,created_by,created_at,last_used_at,revoked_at FROM enterprise_api_credential ORDER BY id DESC",(r,n)->new CredentialView(r.getLong(1),r.getString(2),List.of((String[])r.getArray(3).getArray()),r.getString(4),r.getObject(5,java.time.OffsetDateTime.class),r.getObject(6,java.time.OffsetDateTime.class),r.getObject(7,java.time.OffsetDateTime.class)));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) Created create(@Valid @RequestBody CreateRequest input,Authentication actor){
        if(!SCOPES.containsAll(input.scopes()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"凭据范围无效");
        String token="si_live_"+Base64.getUrlEncoder().withoutPadding().encodeToString(random.generateSeed(32));String digest=sha256(token);
        Long id=jdbc.queryForObject("INSERT INTO enterprise_api_credential(label,secret_sha256,scopes,created_by) VALUES (?,?,string_to_array(?,','),?) RETURNING id",Long.class,input.label().trim(),digest,String.join(",",input.scopes()),actor.getName());
        return new Created(id,token,"此密钥仅显示一次，请立即保存。");
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void revoke(@PathVariable long id){if(jdbc.update("UPDATE enterprise_api_credential SET revoked_at=CURRENT_TIMESTAMP WHERE id=? AND revoked_at IS NULL",id)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"凭据不存在或已撤销");}
    private String sha256(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    record CreateRequest(@NotBlank @Size(max=100) String label,@NotEmpty List<@NotBlank String> scopes){}
    record CredentialView(long id,String label,List<String> scopes,String createdBy,java.time.OffsetDateTime createdAt,java.time.OffsetDateTime lastUsedAt,java.time.OffsetDateTime revokedAt){}
    record Created(long id,String apiKey,String message){}
}
