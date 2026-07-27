package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.AnnotationTask;
import com.mingfa.annotation.domain.DomainEnums;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AnnotationTaskRepository extends MongoRepository<AnnotationTask, String> {
    Page<AnnotationTask> findByDeletedFalse(Pageable pageable);
    Page<AnnotationTask> findByAssigneeIdAndDeletedFalse(String assigneeId, Pageable pageable);
    Page<AnnotationTask> findByStatusAndDeletedFalse(DomainEnums.TaskStatus status, Pageable pageable);
    Optional<AnnotationTask> findByIdAndDeletedFalse(String id);
    long countByStatusAndDeletedFalse(DomainEnums.TaskStatus status);
}
