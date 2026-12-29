package com.smartinspect.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface FacilityLocationRepository extends JpaRepository<FacilityLocation, Long> {
    List<FacilityLocation> findAllByEnterpriseCode(String enterpriseCode);
    Optional<FacilityLocation> findByIdAndEnterpriseCode(Long id, String enterpriseCode);
}
