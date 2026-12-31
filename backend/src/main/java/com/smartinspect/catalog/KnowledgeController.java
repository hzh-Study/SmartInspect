package com.smartinspect.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/knowledge")
@Transactional
class KnowledgeController {
    private static final Set<String> TYPES=Set.of("FAULT_CASE","MANUAL","FAQ");
    private final KnowledgeArticleRepository articles;
    private final DeviceCategoryRepository categories;
    KnowledgeController(KnowledgeArticleRepository articles,DeviceCategoryRepository categories){this.articles=articles;this.categories=categories;}

    @GetMapping
    java.util.List<ArticleView> search(@RequestParam(required=false) String q,@RequestParam(required=false) String type,
            @RequestParam(required=false) Long categoryId,@RequestParam(defaultValue="false") boolean includeInactive,Authentication actor){
        if(includeInactive) requireAdmin(actor);
        String query=q==null?"":q.trim().toLowerCase(Locale.ROOT);
        if(query.length()>100)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"关键词不能超过 100 个字符");
        String normalizedType=normalizeType(type);
        return articles.findAll().stream().filter(a->includeInactive||a.isActive())
            .filter(a->normalizedType==null||normalizedType.equals(a.getArticleType()))
            .filter(a->categoryId==null||(a.getCategory()!=null&&categoryId.equals(a.getCategory().getId())))
            .filter(a->query.isEmpty()||(a.getTitle()+" "+a.getKeywords()+" "+a.getContent()).toLowerCase(Locale.ROOT).contains(query))
            .sorted(java.util.Comparator.comparing(KnowledgeArticle::getUpdatedAt).reversed()).map(ArticleView::from).toList();
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    ArticleView create(@Valid @RequestBody ArticleInput input,Authentication actor){
        requireAdmin(actor);String enterprise=(String)actor.getDetails();
        KnowledgeArticle article=new KnowledgeArticle(enterprise,normalizeType(input.type()),category(input.categoryId(),enterprise),input.title().trim(),cleanKeywords(input.keywords()),input.content().trim(),actor.getName());
        return ArticleView.from(articles.save(article));
    }

    @PutMapping("/{id}")
    ArticleView update(@PathVariable Long id,@Valid @RequestBody ArticleInput input,Authentication actor){
        requireAdmin(actor);String enterprise=(String)actor.getDetails();
        KnowledgeArticle article=articles.findByIdAndEnterpriseCode(id,enterprise).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"知识文章不存在"));
        article.update(normalizeType(input.type()),category(input.categoryId(),enterprise),input.title().trim(),cleanKeywords(input.keywords()),input.content().trim(),input.active());
        return ArticleView.from(article);
    }

    private DeviceCategory category(Long id,String enterprise){if(id==null)return null;return categories.findByIdAndEnterpriseCode(id,enterprise).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"设备分类不存在"));}
    private String normalizeType(String type){if(type==null||type.isBlank())return null;String value=type.trim().toUpperCase(Locale.ROOT);if(!TYPES.contains(value))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"知识类型无效");return value;}
    private String cleanKeywords(String keywords){return keywords==null?"":keywords.trim().replaceAll("\\s+"," ");}
    private void requireAdmin(Authentication actor){if(actor==null||actor.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_ADMIN")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"仅管理员可维护知识库");}
    record ArticleInput(@NotBlank @Size(max=20) String type,Long categoryId,@NotBlank @Size(max=200) String title,@Size(max=500) String keywords,@NotBlank @Size(max=12000) String content,boolean active){}
    record ArticleView(Long id,String type,Long categoryId,String category,String title,String keywords,String content,boolean active,String createdBy,OffsetDateTime updatedAt){static ArticleView from(KnowledgeArticle a){return new ArticleView(a.getId(),a.getArticleType(),a.getCategory()==null?null:a.getCategory().getId(),a.getCategory()==null?null:a.getCategory().getName(),a.getTitle(),a.getKeywords(),a.getContent(),a.isActive(),a.getCreatedBy(),a.getUpdatedAt());}}
}
