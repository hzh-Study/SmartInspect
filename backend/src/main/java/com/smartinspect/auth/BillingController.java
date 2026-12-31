package com.smartinspect.auth;

import com.smartinspect.PlanQuotaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/billing")
@Transactional
class BillingController {
    private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    private final JdbcTemplate jdbc;private final PlanQuotaService quota;
    BillingController(JdbcTemplate jdbc,PlanQuotaService quota){this.jdbc=jdbc;this.quota=quota;}
    @GetMapping("/plans") List<PlanView> plans(){return jdbc.query("SELECT plan_code,display_name,device_limit,user_limit,ai_monthly_limit,simulated_monthly_price_fen FROM subscription_plan ORDER BY simulated_monthly_price_fen,plan_code",(r,n)->new PlanView(r.getString(1),r.getString(2),r.getInt(3),r.getInt(4),r.getInt(5),r.getLong(6),true));}
    @GetMapping("/usage") PlanQuotaService.Usage usage(Authentication actor){return quota.usage((String)actor.getDetails());}
    @PostMapping("/plan") PlanQuotaService.Usage choosePlan(@Valid @RequestBody PlanRequest input,Authentication actor){requireAdmin(actor);var plan=jdbc.query("SELECT device_limit,user_limit,ai_monthly_limit FROM subscription_plan WHERE plan_code=?",r->r.next()?new int[]{r.getInt(1),r.getInt(2),r.getInt(3)}:null,input.planCode());if(plan==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"套餐不存在");return quota.updatePlan((String)actor.getDetails(),input.planCode(),plan[0],plan[1],plan[2]);}
    @PostMapping("/invoices/current") InvoiceView createCurrentInvoice(Authentication actor){String enterprise=(String)actor.getDetails();LocalDate month=LocalDate.now(ZONE).withDayOfMonth(1);jdbc.update("INSERT INTO billing_invoice(enterprise_code,billing_month,plan_code,amount_fen) SELECT e.code,?,e.trial_plan,p.simulated_monthly_price_fen FROM enterprise e JOIN subscription_plan p ON p.plan_code=e.trial_plan WHERE e.code=? ON CONFLICT(enterprise_code,billing_month) DO NOTHING",month,enterprise);return invoice(enterprise,month);}
    @GetMapping("/invoices") List<InvoiceView> invoices(Authentication actor){return jdbc.query("SELECT id,billing_month,plan_code,amount_fen,status,created_at,paid_at FROM billing_invoice ORDER BY billing_month DESC,id DESC",(r,n)->new InvoiceView(r.getLong(1),r.getObject(2,LocalDate.class),r.getString(3),r.getLong(4),r.getString(5),r.getObject(6,OffsetDateTime.class),r.getObject(7,OffsetDateTime.class)));}
    @PostMapping("/invoices/{id}/simulate-settle") InvoiceView simulateSettle(@PathVariable long id,Authentication actor){requireAdmin(actor);String enterprise=(String)actor.getDetails();int updated=jdbc.update("UPDATE billing_invoice SET status='SIMULATED_PAID',paid_at=COALESCE(paid_at,CURRENT_TIMESTAMP) WHERE id=? AND status='DUE'",id);if(updated==0){var existing=jdbc.query("SELECT status FROM billing_invoice WHERE id=?",r->r.next()?r.getString(1):null,id);if(existing==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"账单不存在");if(!"SIMULATED_PAID".equals(existing))throw new ResponseStatusException(HttpStatus.CONFLICT,"账单状态已变化");}return jdbc.query("SELECT id,billing_month,plan_code,amount_fen,status,created_at,paid_at FROM billing_invoice WHERE id=?",r->r.next()?new InvoiceView(r.getLong(1),r.getObject(2,LocalDate.class),r.getString(3),r.getLong(4),r.getString(5),r.getObject(6,OffsetDateTime.class),r.getObject(7,OffsetDateTime.class)):null,id);}
    private InvoiceView invoice(String enterprise,LocalDate month){return jdbc.query("SELECT id,billing_month,plan_code,amount_fen,status,created_at,paid_at FROM billing_invoice WHERE enterprise_code=? AND billing_month=?",r->r.next()?new InvoiceView(r.getLong(1),r.getObject(2,LocalDate.class),r.getString(3),r.getLong(4),r.getString(5),r.getObject(6,OffsetDateTime.class),r.getObject(7,OffsetDateTime.class)):null,enterprise,month);}
    private void requireAdmin(Authentication actor){if(actor.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_ADMIN")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"仅企业管理员可管理套餐和模拟账单");}
    record PlanView(String code,String name,int deviceLimit,int userLimit,int aiMonthlyLimit,long simulatedMonthlyPriceFen,boolean simulated){}
    record PlanRequest(@NotBlank String planCode){}
    record InvoiceView(long id,LocalDate billingMonth,String planCode,long amountFen,String status,OffsetDateTime createdAt,OffsetDateTime paidAt){}
}
