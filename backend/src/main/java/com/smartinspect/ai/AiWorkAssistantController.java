package com.smartinspect.ai;

import com.smartinspect.PlanQuotaService;
import com.smartinspect.RequestTransactionBoundary;
import com.smartinspect.repairs.RepairOrder;
import com.smartinspect.repairs.RepairOrderRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ai/work-orders")
class AiWorkAssistantController {
    private final RepairOrderRepository repairs;
    private final AiTextProvider provider;
    private final PlanQuotaService quota;
    private final JdbcTemplate jdbc;
    private final RequestTransactionBoundary requestTransactions;

    AiWorkAssistantController(RepairOrderRepository repairs, AiTextProvider provider, PlanQuotaService quota, JdbcTemplate jdbc,
            RequestTransactionBoundary requestTransactions) {
        this.repairs = repairs;
        this.provider = provider;
        this.quota = quota;
        this.jdbc = jdbc;
        this.requestTransactions = requestTransactions;
    }

    @PostMapping("/{ticket}/draft")
    DraftView draft(@PathVariable String ticket, @Valid @RequestBody DraftRequest input, Authentication actor) {
        String instruction = switch (input.kind()) {
            case "SUMMARY" -> "将维修员提供的内容整理为简洁工单摘要。只使用给定信息，缺失处写明未提供，不推断安全结论。";
            case "REPORT" -> "将维修员提供的内容整理为结构清晰的维修报告，包含现象、原因、处理、材料和待跟进项；没有的信息标记未提供。不得编造事实或宣称设备安全。";
            case "CLASSIFICATION" -> "根据维修员提供的内容给出建议分类标签及简短理由。明确这是待人工核对的建议，不作安全判断，不编造事实。";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "草稿类型无效");
        };
        RepairOrder order = repairs.findByTicketNo(ticket)
            .filter(r -> actor.getName().equals(r.getTechnicianEmployeeNo()))
            .filter(r -> "IN_PROGRESS".equals(r.getStatus()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "进行中的维修工单不存在或无权访问"));
        String context = "设备：" + order.getEquipment().getName() + "（" + order.getEquipment().getCode() + "）\n"
            + "报修描述：" + order.getDescription() + "\n"
            + "维修员填写的故障原因：" + input.cause().trim() + "\n"
            + "维修员填写的处理方式：" + input.resolution().trim() + "\n"
            + "备件/耗材：" + input.parts().trim();
        if (!provider.configured()) return new DraftView(false, "AI 服务未配置。你仍可手动填写维修记录。", null, null);
        String tenant = (String) actor.getDetails();
        quota.reserveAiCapacity(tenant,actor.getName(),"WORK_ASSISTANT",UUID.randomUUID().toString());
        String text = requestTransactions.withoutRequestTransaction(
            () -> provider.complete(instruction, context, "请生成" + input.kind() + "草稿"));
        return new DraftView(true, "以下内容是待人工核对的草稿，不会自动保存到维修记录。", text, provider.model());
    }

    record DraftRequest(@NotBlank String kind, @NotBlank @Size(max=2000) String cause,
                        @NotBlank @Size(max=2000) String resolution, @NotBlank @Size(max=2000) String parts) {}
    record DraftView(boolean generated, String message, String draft, String provider) {}
}
