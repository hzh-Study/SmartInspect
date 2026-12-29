package com.smartinspect.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DeviceCategoryRepository extends JpaRepository<DeviceCategory, Long> {
    boolean existsByName(String name);
    boolean existsByNameAndEnterpriseCode(String name, String enterpriseCode);
}
