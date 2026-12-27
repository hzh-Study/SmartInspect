package com.smartinspect.repairs;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RepairOrderRepository extends JpaRepository<RepairOrder,Long>{List<RepairOrder> findByReporterEmployeeNoOrderByCreatedAtDesc(String reporter);Optional<RepairOrder> findByTicketNo(String ticketNo);List<RepairOrder> findByEquipmentCodeAndStatusInOrderByCreatedAtDesc(String code, List<String> statuses);
 @org.springframework.data.jpa.repository.Query("select distinct r from RepairOrder r left join r.followers f where r.reporterEmployeeNo = :employee or f = :employee order by r.createdAt desc")
 List<RepairOrder> findRelated(@org.springframework.data.repository.query.Param("employee") String employee);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select r from RepairOrder r where r.ticketNo=:ticket")
 Optional<RepairOrder> findForUpdate(@org.springframework.data.repository.query.Param("ticket") String ticket);
 List<RepairOrder> findByTechnicianEmployeeNoOrderByCreatedAtDesc(String technician);
 boolean existsByEquipmentIdAndStatusIn(Long equipmentId,List<String> statuses);
 List<RepairOrder> findByEquipmentIdAndStatusIn(Long equipmentId,List<String> statuses);
 boolean existsByTechnicianEmployeeNoAndStatusIn(String employee,List<String> statuses);}
