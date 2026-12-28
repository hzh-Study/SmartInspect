package com.smartinspect.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    @org.springframework.data.jpa.repository.Query("select u from AppUser u where u.enterpriseCode = 'default' and u.employeeNo = :employeeNo")
    Optional<AppUser> findByEmployeeNo(@org.springframework.data.repository.query.Param("employeeNo") String employeeNo);
    @org.springframework.data.jpa.repository.Query("select case when count(u) > 0 then true else false end from AppUser u where u.enterpriseCode = 'default' and u.employeeNo = :employeeNo")
    boolean existsByEmployeeNo(@org.springframework.data.repository.query.Param("employeeNo") String employeeNo);
    Optional<AppUser> findByEnterpriseCodeAndEmployeeNo(String enterpriseCode, String employeeNo);
    boolean existsByEnterpriseCodeAndEmployeeNo(String enterpriseCode, String employeeNo);
    java.util.List<AppUser> findAllByEnterpriseCode(String enterpriseCode);
}
