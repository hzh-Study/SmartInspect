package com.smartinspect.catalog;

import jakarta.persistence.*;
@Entity @Table(name = "equipment", uniqueConstraints = @UniqueConstraint(name = "uk_equipment_enterprise_code", columnNames = {"enterprise_code", "code"}))
public class Equipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 64) private String code;
    @Column(nullable = false, length = 160) private String name;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "category_id") private DeviceCategory category;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "location_id") private FacilityLocation location;
    @Column(nullable = false, length = 20) private String status = "ENABLED";
    @Column(name="owner_employee_no",length=64) private String ownerEmployeeNo;
    @Column(name="warranty_provider",length=160) private String warrantyProvider;
    @Column(name="warranty_expires_on") private java.time.LocalDate warrantyExpiresOn;
    @Column(name="warranty_notes",length=1000) private String warrantyNotes;
    protected Equipment() {}
    public Equipment(String code, String name, DeviceCategory category, FacilityLocation location) { this.code = code; this.name = name; this.category = category; this.location = location; }
    public Long getId() { return id; } public String getCode() { return code; } public String getName() { return name; }
    public DeviceCategory getCategory() { return category; } public FacilityLocation getLocation() { return location; } public String getStatus() { return status; } public void disable(){this.status="DISABLED";} public void enable(){this.status="ENABLED";} public void archive(){this.status="ARCHIVED";} public void scrap(){this.status="SCRAPPED";}
    public String getOwnerEmployeeNo(){return ownerEmployeeNo;} public void setOwnerEmployeeNo(String employee){ownerEmployeeNo=employee;}
    public String getWarrantyProvider(){return warrantyProvider;} public java.time.LocalDate getWarrantyExpiresOn(){return warrantyExpiresOn;} public String getWarrantyNotes(){return warrantyNotes;}
    public void updateWarranty(String provider,java.time.LocalDate expiresOn,String notes){warrantyProvider=provider;warrantyExpiresOn=expiresOn;warrantyNotes=notes;}
}

