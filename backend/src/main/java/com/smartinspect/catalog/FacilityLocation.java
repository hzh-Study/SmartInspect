package com.smartinspect.catalog;

import jakarta.persistence.*;
@Entity @Table(name = "facility_location")
public class FacilityLocation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 120) private String name;
    @Column(name = "enterprise_code", nullable = false, length = 64) private String enterpriseCode = "default";
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_id") private FacilityLocation parent;
    protected FacilityLocation() {}
    public FacilityLocation(String name, FacilityLocation parent) { this.name = name; this.parent = parent; }
    public FacilityLocation(String enterpriseCode,String name,FacilityLocation parent){this(name,parent);this.enterpriseCode=enterpriseCode;}
    public Long getId() { return id; } public String getName() { return name; } public FacilityLocation getParent() { return parent; }
    public String getEnterpriseCode() { return enterpriseCode; }
}
