package com.smartinspect.catalog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface InspectionItemRepository extends JpaRepository<InspectionItem, Long> { List<InspectionItem> findByEquipmentIdOrderBySortOrder(Long equipmentId); }
