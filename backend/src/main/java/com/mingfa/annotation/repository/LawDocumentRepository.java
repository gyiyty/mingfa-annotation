package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.LawDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LawDocumentRepository extends MongoRepository<LawDocument, String> {
    Page<LawDocument> findByDeletedFalse(Pageable pageable);
    Optional<LawDocument> findByIdAndDeletedFalse(String id);
    long countByDeletedFalse();
}
