package com.smartinspect.catalog;

import jakarta.persistence.*;
@Entity @Table(name = "inspection_item")
public class InspectionItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "equipment_id") private Equipment equipment;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, length = 500) private String standard;
    @Column(name = "sort_order", nullable = false) private int sortOrder;
    protected InspectionItem() {}
    public InspectionItem(Equipment equipment, String name, String standard, int sortOrder) { this.equipment = equipment; this.name = name; this.standard = standard; this.sortOrder = sortOrder; }
    public Long getId() { return id; } public Equipment getEquipment() { return equipment; } public String getName() { return name; } public String getStandard() { return standard; } public int getSortOrder() { return sortOrder; }
}
