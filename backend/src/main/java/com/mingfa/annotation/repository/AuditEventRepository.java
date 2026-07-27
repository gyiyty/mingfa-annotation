package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.AuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditEventRepository extends MongoRepository<AuditEvent, String> {
    Page<AuditEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
