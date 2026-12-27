package com.smartinspect.catalog;

import jakarta.persistence.*;
@Entity @Table(name = "facility_location")
public class FacilityLocation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 120) private String name;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_id") private FacilityLocation parent;
    protected FacilityLocation() {}
    public FacilityLocation(String name, FacilityLocation parent) { this.name = name; this.parent = parent; }
    public Long getId() { return id; } public String getName() { return name; } public FacilityLocation getParent() { return parent; }
}
