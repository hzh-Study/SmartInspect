package com.smartinspect.planning;
import org.springframework.data.jpa.repository.JpaRepository;
public interface InspectionPlanRepository extends JpaRepository<InspectionPlan,Long> { java.util.List<InspectionPlan> findByActiveTrue(); boolean existsByAssigneeEmployeeNoAndActiveTrue(String employee); java.util.List<InspectionPlan> findByAssigneeEmployeeNoAndActiveTrue(String employee); }

