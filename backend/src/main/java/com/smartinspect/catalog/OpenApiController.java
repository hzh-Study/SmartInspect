package com.smartinspect.catalog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/open/v1")
class OpenApiController {
    private final EquipmentRepository equipment;
    OpenApiController(EquipmentRepository equipment){this.equipment=equipment;}
    @GetMapping("/equipment") List<DeviceView> equipment(){return equipment.findAll().stream().filter(d->!"ARCHIVED".equals(d.getStatus())).map(d->new DeviceView(d.getCode(),d.getName(),d.getCategory().getName(),d.getLocation().getName(),d.getStatus())).toList();}
    record DeviceView(String code,String name,String category,String location,String status){}
}
