package com.smartinspect.catalog;

import jakarta.persistence.*;
@Entity @Table(name = "device_category")
public class DeviceCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 100) private String name;
    protected DeviceCategory() {}
    public DeviceCategory(String name) { this.name = name; }
    public Long getId() { return id; } public String getName() { return name; }
}
