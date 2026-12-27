package com.smartinspect.repairs;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
@Entity @Table(name="repair_work") class RepairWork {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="repair_id") private RepairOrder repair;
 @Column(nullable=false,length=64) private String technician;
 @Column(nullable=false,length=2000) private String cause;
 @Column(nullable=false,length=2000) private String resolution;
 @Column(nullable=false,length=2000) private String parts;
 @Column(nullable=false) private int minutes;
 @Column(name="completed_at",nullable=false) private OffsetDateTime completedAt;
 @ElementCollection @CollectionTable(name="repair_work_photo",joinColumns=@JoinColumn(name="work_id")) @Column(name="object_key",nullable=false,length=500) private List<String> photos=new ArrayList<>();
 protected RepairWork(){}
 RepairWork(RepairOrder repair,String technician,String cause,String resolution,String parts,int minutes){this.repair=repair;this.technician=technician;this.cause=cause;this.resolution=resolution;this.parts=parts;this.minutes=minutes;this.completedAt=OffsetDateTime.now();}
 void addPhoto(String key){photos.add(key);}
 Long getId(){return id;} String getTechnician(){return technician;} String getCause(){return cause;} String getResolution(){return resolution;} String getParts(){return parts;} int getMinutes(){return minutes;} OffsetDateTime getCompletedAt(){return completedAt;} List<String> getPhotos(){return photos;}
}
