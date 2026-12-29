package com.smartinspect.catalog;

import jakarta.persistence.*;
@Entity @Table(name = "device_category", uniqueConstraints = @UniqueConstraint(name = "uk_category_enterprise_name", columnNames = {"enterprise_code", "name"}))
public class DeviceCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 100) private String name;
    @Column(name = "enterprise_code", nullable = false, length = 64) private String enterpriseCode = "default";
    protected DeviceCategory() {}
    public DeviceCategory(String name) { this.name = name; }
    public Long getId() { return id; } public String getName() { return name; }
    public String getEnterpriseCode() { return enterpriseCode; }
}
