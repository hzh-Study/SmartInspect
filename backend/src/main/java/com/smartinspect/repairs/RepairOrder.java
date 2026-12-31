package com.smartinspect.repairs;

import com.smartinspect.catalog.Equipment;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
@Entity @Table(name="repair_order")
public class RepairOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="ticket_no",nullable=false,unique=true,length=40) private String ticketNo;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="equipment_id") private Equipment equipment;
 @Column(name="reporter_employee_no",nullable=false,length=64) private String reporterEmployeeNo;
 @Column(nullable=false,length=2000) private String description;
 @Column(name="photo_key",length=500) private String photoKey;
 @Column(nullable=false,length=20) private String status="NEW";
 @Column(name="created_at",nullable=false) private OffsetDateTime createdAt;
 @Column(name="technician_employee_no",length=64) private String technicianEmployeeNo;
 @Column(nullable=false,length=10) private String priority="NORMAL";
 @Column(name="response_due_at") private OffsetDateTime responseDueAt;
 @Column(name="completion_due_at") private OffsetDateTime completionDueAt;
 @Column(name="rating_score") private Integer ratingScore;
 @Column(name="rating_comment",length=500) private String ratingComment;
 @Column(name="rated_at") private OffsetDateTime ratedAt;
 @Column(name="original_ticket_no",length=40) private String originalTicketNo;
 @Version @Column(nullable=false) private long version;
 @ElementCollection @CollectionTable(name="repair_follower",joinColumns=@JoinColumn(name="repair_id"))
 @Column(name="employee_no",nullable=false,length=64) private Set<String> followers=new HashSet<>();
 protected RepairOrder(){}
 public RepairOrder(String ticketNo,Equipment equipment,String reporter,String description,String photoKey,OffsetDateTime createdAt){this.ticketNo=ticketNo;this.equipment=equipment;this.reporterEmployeeNo=reporter;this.description=description;this.photoKey=photoKey;this.createdAt=createdAt;}
 public Long getId(){return id;} public String getTicketNo(){return ticketNo;} public Equipment getEquipment(){return equipment;} public String getReporterEmployeeNo(){return reporterEmployeeNo;} public String getDescription(){return description;} public String getPhotoKey(){return photoKey;} public String getStatus(){return status;} public OffsetDateTime getCreatedAt(){return createdAt;}
 public Set<String> getFollowers(){return followers;}
 public String getTechnicianEmployeeNo(){return technicianEmployeeNo;} public long getVersion(){return version;}
 public String getPriority(){return priority;} public OffsetDateTime getResponseDueAt(){return responseDueAt;} public OffsetDateTime getCompletionDueAt(){return completionDueAt;}
 public void setServiceTargets(String priority,OffsetDateTime responseDueAt,OffsetDateTime completionDueAt){this.priority=priority;this.responseDueAt=responseDueAt;this.completionDueAt=completionDueAt;}
 public Integer getRatingScore(){return ratingScore;} public String getRatingComment(){return ratingComment;} public OffsetDateTime getRatedAt(){return ratedAt;}
 public void rate(int score,String comment){ratingScore=score;ratingComment=comment;ratedAt=OffsetDateTime.now();}
 public String getOriginalTicketNo(){return originalTicketNo;} public void setOriginalTicketNo(String ticket){originalTicketNo=ticket;}
 public void assign(String employee){technicianEmployeeNo=employee;status="ASSIGNED";}
 public void accept(){status="IN_PROGRESS";}
 public void complete(){status="PENDING_ACCEPTANCE";}
 public void reject(){status="IN_PROGRESS";} public void approve(){status="COMPLETED";}
 public void close(){status="CLOSED";}
}
