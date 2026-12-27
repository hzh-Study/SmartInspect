package com.smartinspect.inspections;
import org.springframework.data.jpa.repository.JpaRepository;
interface InspectionFollowupRepository extends JpaRepository<InspectionFollowup,Long>{boolean existsByItemId(Long itemId);}
