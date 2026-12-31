package com.smartinspect.planning;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/open/v1/inspections")
class OpenInspectionApiController {
    private final InspectionTaskRepository tasks;
    OpenInspectionApiController(InspectionTaskRepository tasks){this.tasks=tasks;}
    @GetMapping List<TaskView> list(){return tasks.findAll().stream().map(t->new TaskView(t.getId(),t.getExecuteDate().toString(),t.getEquipment().getCode(),t.getEquipment().getName(),t.getStatus(),t.getAssigneeEmployeeNo())).toList();}
    record TaskView(long id,String executeDate,String equipmentCode,String equipmentName,String status,String assigneeEmployeeNo){}
}
