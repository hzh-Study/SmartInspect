package com.smartinspect.repairs;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.time.ZoneId;
import java.util.Map;
import java.util.stream.Collectors;
import com.smartinspect.planning.InspectionTaskRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/metrics")
class MetricsQuestionController {
    private final StatsController stats;
    private final RepairOrderRepository repairs;
    private final InspectionTaskRepository tasks;
    MetricsQuestionController(StatsController stats,RepairOrderRepository repairs,InspectionTaskRepository tasks) { this.stats = stats;this.repairs=repairs;this.tasks=tasks; }

    @PostMapping("/ask") Result ask(@Valid @RequestBody Question input,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        String q = input.question().toLowerCase(Locale.ROOT);
        StatsController.StatsView s = stats.stats(from, to);
        if (containsAny(q,"趋势","trend")) {
            LocalDate start=LocalDate.parse(s.from()),end=LocalDate.parse(s.to());
            if(java.time.temporal.ChronoUnit.DAYS.between(start,end)>365)
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"趋势查询范围不能超过一年");
            boolean inspection=containsAny(q,"巡检","按时","完成率","漏检");
            List<Point> points=new java.util.ArrayList<>();
            Map<Integer,long[]> weekly=new java.util.HashMap<>();
            if(inspection)for(Object[] row:tasks.aggregateWeeklyDueStats(start,end,java.time.OffsetDateTime.now(ZoneId.of("Asia/Shanghai"))))weekly.put(((Number)row[0]).intValue(),new long[]{((Number)row[1]).longValue(),((Number)row[2]).longValue(),((Number)row[3]).longValue()});
            else for(Object[] row:repairs.aggregateWeeklyNewRepairs(start,start.atStartOfDay(ZoneId.of("Asia/Shanghai")).toOffsetDateTime(),end.plusDays(1).atStartOfDay(ZoneId.of("Asia/Shanghai")).toOffsetDateTime()))weekly.put(((Number)row[0]).intValue(),new long[]{((Number)row[1]).longValue()});
            for(LocalDate bucketStart=start;!bucketStart.isAfter(end);bucketStart=bucketStart.plusDays(7)) {
                LocalDate bucketEnd=bucketStart.plusDays(6).isAfter(end)?end:bucketStart.plusDays(6);
                int index=(int)(java.time.temporal.ChronoUnit.DAYS.between(start,bucketStart)/7);
                double value;if(inspection){long[] aggregate=weekly.getOrDefault(index,new long[3]);value=aggregate[0]==0?0:Math.round((aggregate[1]+aggregate[2])*1000.0/aggregate[0])/10.0;}else value=weekly.getOrDefault(index,new long[1])[0];
                points.add(new Point(bucketStart+"–"+bucketEnd,value));
            }
            String measure=inspection?"巡检完成率（%）":"新报修数";
            return result(measure+"趋势",s.from(),s.to(),"按周汇总；"+(inspection?"完成率 =（按时完成 + 逾期补交）/ 应检数。":"新报修按服务端受理时间计数。"),points);
        }
        if (containsAny(q,"高频","故障预警","故障排行","常见故障","fault")) {
            LocalDate start=LocalDate.parse(s.from()),end=LocalDate.parse(s.to());var orders=repairs.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(start.atStartOfDay(ZoneId.of("Asia/Shanghai")).toOffsetDateTime(),end.plusDays(1).atStartOfDay(ZoneId.of("Asia/Shanghai")).toOffsetDateTime());
            Map<String,Long> counts=orders.stream().collect(Collectors.groupingBy(order->order.getEquipment().getCode(),Collectors.counting()));
            List<Point> hotspots=counts.entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).limit(5).map(e->new Point(e.getKey(),e.getValue())).toList();
            String message=hotspots.isEmpty()?"所选日期范围内没有报修记录。":(hotspots.getFirst().value()>=3?"高频关注：":"当前报修最多设备：")+hotspots.getFirst().label()+"（"+(int)hotspots.getFirst().value()+" 次）；该排序按设备报修次数汇总，需结合现场判断。";
            return new Result(true,message,s.from(),s.to(),"按工单受理时间统计每台设备的报修次数；展示前 5 名，不代表根因或安全结论。",hotspots);
        }
        if (containsAny(q,"设备","设备状态","equipment")) {
            return result("设备状态（当前未归档设备）", s.from(), s.to(), "设备数量按当前状态统计，不按日期回溯。",
                List.of(new Point("正常",s.normal()),new Point("故障",s.fault()),new Point("维修中",s.repairing()),new Point("停用",s.disabled())));
        }
        if (containsAny(q,"报修","维修工单","工单")) {
            return result("维修工单",s.from(),s.to(),"新报修按服务端受理时间；验收通过和关闭按最终流转时间。",
                List.of(new Point("新报修",s.newRepairs()),new Point("验收通过",s.completedRepairs()),new Point("已关闭",s.closedRepairs()),new Point("当前未结束",s.openRepairDetails().size())));
        }
        if (containsAny(q,"漏检","漏巡","missed")) {
            return result("巡检漏检",s.from(),s.to(),"漏检数 = 已到期应检任务 - 按时完成数；逾期补交仍计入漏检。",
                List.of(new Point("应检",s.dueTasks()),new Point("按时完成",s.onTimeTasks()),new Point("逾期补交",s.lateTasks()),new Point("漏检",s.missedTasks()),new Point("尚未补交",s.notSubmittedTasks())));
        }
        if (containsAny(q,"完成率","完成情况","按时","巡检率","inspection")) {
            return result("巡检完成与按时情况",s.from(),s.to(),"完成率 =（按时完成 + 逾期补交）/ 应检数；按时率 = 按时完成 / 应检数。系统延迟任务不计入应检数。",
                List.of(new Point("完成率（%）",s.completionRate()==null?0:s.completionRate()),new Point("按时率（%）",s.onTimeRate()==null?0:s.onTimeRate()),new Point("漏检率（%）",s.missedRate()==null?0:s.missedRate())));
        }
        return new Result(false,"支持询问设备状态、巡检完成率/按时率/漏检数、维修工单数量、高频报修设备和按周趋势。请调整问题后重试。",s.from(),s.to(),"",List.of());
    }
    private Result result(String title,String from,String to,String definition,List<Point> points){return new Result(true,title+"："+points.stream().map(p->p.label()+" "+p.value()).reduce((a,b)->a+"；"+b).orElse("暂无数据"),from,to,definition,points);}
    private boolean containsAny(String text,String... needles){for(String needle:needles)if(text.contains(needle))return true;return false;}
    record Question(@NotBlank @Size(max=500) String question){}
    record Point(String label,double value){}
    record Result(boolean answered,String answer,String from,String to,String definition,List<Point> chart){}
}
