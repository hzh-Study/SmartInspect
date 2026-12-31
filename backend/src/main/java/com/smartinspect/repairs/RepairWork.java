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
 @Column(nullable=false,columnDefinition="text") private String summary="";
 @Column(nullable=false,columnDefinition="text") private String classification="";
 @Column(nullable=false) private int minutes;
 @Column(name="completed_at",nullable=false) private OffsetDateTime completedAt;
 @ElementCollection @CollectionTable(name="repair_work_photo",joinColumns=@JoinColumn(name="work_id")) @Column(name="object_key",nullable=false,length=500) private List<String> photos=new ArrayList<>();
 @ElementCollection @CollectionTable(name="repair_work_material",joinColumns=@JoinColumn(name="work_id")) @OrderColumn(name="material_order") private List<WorkMaterial> materials=new ArrayList<>();
 protected RepairWork(){}
 RepairWork(RepairOrder repair,String technician,String cause,String resolution,String parts,String summary,String classification,int minutes){this.repair=repair;this.technician=technician;this.cause=cause;this.resolution=resolution;this.parts=parts;this.summary=summary==null?"":summary;this.classification=classification==null?"":classification;this.minutes=minutes;this.completedAt=OffsetDateTime.now();}
 void addPhoto(String key){photos.add(key);}
 void addMaterial(WorkMaterial material){materials.add(material);} List<WorkMaterial> getMaterials(){return materials;}
 Long getId(){return id;} String getTechnician(){return technician;} String getCause(){return cause;} String getResolution(){return resolution;} String getParts(){return parts;} String getSummary(){return summary;} String getClassification(){return classification;} int getMinutes(){return minutes;} OffsetDateTime getCompletedAt(){return completedAt;} List<String> getPhotos(){return photos;}
}
