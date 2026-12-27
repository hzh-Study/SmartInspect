package com.smartinspect.planning;
import jakarta.persistence.*;
@Entity @Table(name="task_item_snapshot")
public class TaskItemSnapshot {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="task_id") private InspectionTask task;
 @Column(nullable=false,length=160) private String name;
 @Column(nullable=false,length=500) private String standard;
 @Column(name="sort_order",nullable=false) private int sortOrder;
 protected TaskItemSnapshot(){}
 public TaskItemSnapshot(InspectionTask task,String name,String standard,int sortOrder){this.task=task;this.name=name;this.standard=standard;this.sortOrder=sortOrder;}
 public Long getId(){return id;} public String getName(){return name;} public String getStandard(){return standard;} public int getSortOrder(){return sortOrder;}
}
