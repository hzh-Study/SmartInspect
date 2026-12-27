package com.smartinspect.catalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EquipmentRepository extends JpaRepository<Equipment, Long> { boolean existsByCode(String code); Optional<Equipment> findByCode(String code); boolean existsByOwnerEmployeeNo(String employee); java.util.List<Equipment> findByOwnerEmployeeNo(String employee); }
