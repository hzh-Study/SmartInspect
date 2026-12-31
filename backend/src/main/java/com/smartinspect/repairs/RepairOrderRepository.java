package com.smartinspect.repairs;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RepairOrderRepository extends JpaRepository<RepairOrder,Long>{List<RepairOrder> findByReporterEmployeeNoOrderByCreatedAtDesc(String reporter);Optional<RepairOrder> findByTicketNo(String ticketNo);List<RepairOrder> findByEquipmentIdOrderByCreatedAtDesc(Long equipmentId);List<RepairOrder> findByEquipmentCodeAndStatusInOrderByCreatedAtDesc(String code, List<String> statuses);
 @org.springframework.data.jpa.repository.Query("select distinct r from RepairOrder r left join r.followers f where r.reporterEmployeeNo = :employee or f = :employee order by r.createdAt desc")
 List<RepairOrder> findRelated(@org.springframework.data.repository.query.Param("employee") String employee);
 @org.springframework.data.jpa.repository.Query("select distinct r from RepairOrder r left join r.followers f where r.equipment.id=:equipmentId and (:admin=true or r.reporterEmployeeNo=:employee or r.technicianEmployeeNo=:employee or f=:employee) order by r.createdAt desc")
 List<RepairOrder> findDiagnosisHistory(@org.springframework.data.repository.query.Param("equipmentId") Long equipmentId,@org.springframework.data.repository.query.Param("employee") String employee,@org.springframework.data.repository.query.Param("admin") boolean admin);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select r from RepairOrder r where r.ticketNo=:ticket")
 Optional<RepairOrder> findForUpdate(@org.springframework.data.repository.query.Param("ticket") String ticket);
 List<RepairOrder> findByTechnicianEmployeeNoOrderByCreatedAtDesc(String technician);
 List<RepairOrder> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(java.time.OffsetDateTime from,java.time.OffsetDateTime to);
 @org.springframework.data.jpa.repository.Query(value="SELECT (((created_at AT TIME ZONE 'Asia/Shanghai')::date-:fromDate)/7) AS bucket_index,COUNT(*) AS repair_count FROM repair_order WHERE created_at>=:fromAt AND created_at<:untilAt GROUP BY bucket_index ORDER BY bucket_index",nativeQuery=true)
 List<Object[]> aggregateWeeklyNewRepairs(@org.springframework.data.repository.query.Param("fromDate")java.time.LocalDate fromDate,@org.springframework.data.repository.query.Param("fromAt")java.time.OffsetDateTime fromAt,@org.springframework.data.repository.query.Param("untilAt")java.time.OffsetDateTime untilAt);
 boolean existsByEquipmentIdAndStatusIn(Long equipmentId,List<String> statuses);
 List<RepairOrder> findByEquipmentIdAndStatusIn(Long equipmentId,List<String> statuses);
 boolean existsByTechnicianEmployeeNoAndStatusIn(String employee,List<String> statuses);}
