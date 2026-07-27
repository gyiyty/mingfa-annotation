package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.LawArticle;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface LawArticleRepository extends MongoRepository<LawArticle, String> {
    List<LawArticle> findByLawIdAndDeletedFalseOrderByOrderIndexAsc(String lawId);
    Optional<LawArticle> findByIdAndDeletedFalse(String id);
    long countByLawIdAndDeletedFalse(String lawId);
    long countByDeletedFalse();
}
