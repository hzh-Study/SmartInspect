package com.smartinspect.auth;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findAllByEnterpriseCodeOrderById(String enterpriseCode);
    Optional<Department> findByEnterpriseCodeAndId(String enterpriseCode, Long id);
}
