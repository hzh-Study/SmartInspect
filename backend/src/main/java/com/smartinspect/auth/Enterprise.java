package com.smartinspect.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "enterprise")
class Enterprise {
    @Id @Column(length = 64) private String code;
    @Column(nullable = false, length = 120) private String name;
    protected Enterprise() {}
    Enterprise(String code, String name) { this.code = code; this.name = name; }
    String getCode() { return code; }
}
