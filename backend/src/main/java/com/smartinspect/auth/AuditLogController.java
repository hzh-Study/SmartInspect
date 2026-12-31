package com.smartinspect.auth;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/audit-logs")
@Transactional(readOnly=true)
class AuditLogController {
    private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    private final JdbcTemplate jdbc;
    AuditLogController(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @GetMapping List<AuditRow> list(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required=false) String employeeNo,@RequestParam(required=false) String path){return select(from,to,employeeNo,path);}
    @GetMapping("/export") ResponseEntity<byte[]> export(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required=false) String employeeNo,@RequestParam(required=false) String path){
        StringBuilder csv=new StringBuilder("\uFEFF时间,员工,操作,路径,响应状态\r\n");for(AuditRow row:select(from,to,employeeNo,path))csv.append(cell(row.createdAt())).append(',').append(cell(row.employeeNo())).append(',').append(cell(row.method())).append(',').append(cell(row.path())).append(',').append(cell(row.responseStatus())).append("\r\n");
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=smartinspect-audit.csv").header(HttpHeaders.CONTENT_TYPE,"text/csv;charset=UTF-8").body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
    private List<AuditRow> select(LocalDate from,LocalDate to,String employeeNo,String path){
        if(from!=null&&to!=null&&to.isBefore(from))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"结束日期不能早于开始日期");
        StringBuilder sql=new StringBuilder("SELECT created_at,employee_no,http_method,request_path,response_status FROM operation_audit WHERE 1=1");List<Object> args=new ArrayList<>();
        if(from!=null){sql.append(" AND created_at>=?");args.add(Timestamp.from(from.atStartOfDay(ZONE).toInstant()));}if(to!=null){sql.append(" AND created_at<?");args.add(Timestamp.from(to.plusDays(1).atStartOfDay(ZONE).toInstant()));}
        if(employeeNo!=null&&!employeeNo.isBlank()){sql.append(" AND employee_no=?");args.add(employeeNo.trim());}if(path!=null&&!path.isBlank()){sql.append(" AND strpos(request_path,?)>0");args.add(path.trim());}
        sql.append(" ORDER BY created_at DESC,id DESC LIMIT 500");return jdbc.query(sql.toString(),(rs,row)->new AuditRow(rs.getObject(1,OffsetDateTime.class),rs.getString(2),rs.getString(3),rs.getString(4),rs.getInt(5)),args.toArray());
    }
    private String cell(Object value){String text=String.valueOf(value);if(!text.isEmpty()&&"=+-@\t".indexOf(text.charAt(0))>=0)text="'"+text;return "\""+text.replace("\"","\"\"")+"\"";}
    record AuditRow(OffsetDateTime createdAt,String employeeNo,String method,String path,int responseStatus){}
}
