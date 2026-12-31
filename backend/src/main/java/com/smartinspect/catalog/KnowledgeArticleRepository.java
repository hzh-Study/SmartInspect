package com.smartinspect.catalog;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface KnowledgeArticleRepository extends JpaRepository<KnowledgeArticle,Long> {
    List<KnowledgeArticle> findByActiveTrueOrderByUpdatedAtDesc();
    Optional<KnowledgeArticle> findByIdAndEnterpriseCode(Long id,String enterpriseCode);
}
