package com.smartinspect.catalog;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name="knowledge_article")
class KnowledgeArticle {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="enterprise_code",nullable=false,length=64) private String enterpriseCode="default";
    @Column(name="article_type",nullable=false,length=20) private String articleType;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="category_id") private DeviceCategory category;
    @Column(nullable=false,length=200) private String title;
    @Column(nullable=false,length=500) private String keywords="";
    @Column(nullable=false,columnDefinition="text") private String content;
    @Column(nullable=false) private boolean active=true;
    @Column(name="created_by",nullable=false,length=64) private String createdBy;
    @Column(name="updated_at",nullable=false) private OffsetDateTime updatedAt=OffsetDateTime.now();
    protected KnowledgeArticle() {}
    KnowledgeArticle(String enterpriseCode,String articleType,DeviceCategory category,String title,String keywords,String content,String createdBy){this.enterpriseCode=enterpriseCode;this.articleType=articleType;this.category=category;this.title=title;this.keywords=keywords;this.content=content;this.createdBy=createdBy;}
    void update(String articleType,DeviceCategory category,String title,String keywords,String content,boolean active){this.articleType=articleType;this.category=category;this.title=title;this.keywords=keywords;this.content=content;this.active=active;this.updatedAt=OffsetDateTime.now();}
    Long getId(){return id;} String getEnterpriseCode(){return enterpriseCode;} String getArticleType(){return articleType;} DeviceCategory getCategory(){return category;} String getTitle(){return title;} String getKeywords(){return keywords;} String getContent(){return content;} boolean isActive(){return active;} String getCreatedBy(){return createdBy;} OffsetDateTime getUpdatedAt(){return updatedAt;}
}
