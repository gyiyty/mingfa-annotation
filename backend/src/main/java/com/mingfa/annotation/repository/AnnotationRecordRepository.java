package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.AnnotationRecord;
import com.mingfa.annotation.domain.DomainEnums;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AnnotationRecordRepository extends MongoRepository<AnnotationRecord, String> {
    List<AnnotationRecord> findByTaskIdAndDeletedFalse(String taskId);
    Optional<AnnotationRecord> findByTaskIdAndTargetIdAndScopeAndDeletedFalse(
            String taskId, String targetId, DomainEnums.AnnotationScope scope);
}
