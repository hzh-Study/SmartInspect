package com.smartinspect.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DeviceCategoryRepository extends JpaRepository<DeviceCategory, Long> {
    java.util.Optional<DeviceCategory> findByIdAndEnterpriseCode(Long id, String enterpriseCode);
    boolean existsByName(String name);
    boolean existsByNameAndEnterpriseCode(String name, String enterpriseCode);
}
