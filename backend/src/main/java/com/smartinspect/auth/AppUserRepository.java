package com.smartinspect.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmployeeNo(String employeeNo);
    boolean existsByEmployeeNo(String employeeNo);
}
