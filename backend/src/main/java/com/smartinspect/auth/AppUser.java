package com.smartinspect.auth;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "app_user")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "employee_no", nullable = false, length = 64)
    private String employeeNo;
    @Column(name = "enterprise_code", nullable = false, length = 64)
    private String enterpriseCode = "default";
    @Column(nullable = false, length = 120)
    private String name;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "app_user_role", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING) @Column(name = "role", nullable = false, length = 20)
    private Set<Role> roles = new LinkedHashSet<>();
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = true;

    protected AppUser() {}
    public AppUser(String employeeNo, String name, String passwordHash, Set<Role> roles) {
        this.employeeNo = employeeNo;
        this.name = name;
        this.passwordHash = passwordHash;
        this.roles = new LinkedHashSet<>(roles);
        this.roles.add(Role.EMPLOYEE);
    }
    public AppUser(String enterpriseCode, String employeeNo, String name, String passwordHash, Set<Role> roles) {
        this(employeeNo, name, passwordHash, roles);
        this.enterpriseCode = enterpriseCode;
    }
    public Long getId() { return id; }
    public String getEmployeeNo() { return employeeNo; }
    public String getEnterpriseCode() { return enterpriseCode; }
    public String getName() { return name; }
    public String getPasswordHash() { return passwordHash; }
    public Set<Role> getRoles() { return Set.copyOf(roles); }
    public boolean hasRole(Role role) { return roles.contains(role); }
    public boolean isEnabled() { return enabled; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void changePassword(String passwordHash) { this.passwordHash = passwordHash; this.mustChangePassword = false; }
    public void resetPassword(String passwordHash) { this.passwordHash = passwordHash; this.mustChangePassword = true; }
    public void disable(){enabled=false;} public void setRoles(Set<Role> roles){this.roles=new LinkedHashSet<>(roles);}
}

