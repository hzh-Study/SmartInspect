package com.smartinspect.auth;

import jakarta.persistence.*;

@Entity
@Table(name = "department")
class Department {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name="enterprise_code", nullable=false, length=64) private String enterpriseCode;
    @Column(nullable=false, length=120) private String name;
    @Column(name="parent_id") private Long parentId;
    protected Department() {}
    Department(String enterpriseCode, String name, Long parentId) { this.enterpriseCode=enterpriseCode; this.name=name; this.parentId=parentId; }
    Long getId() { return id; }
    String getName() { return name; }
    Long getParentId() { return parentId; }
    void update(String name, Long parentId) { this.name=name; this.parentId=parentId; }
}
