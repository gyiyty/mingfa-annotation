package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.ReviewRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReviewRecordRepository extends MongoRepository<ReviewRecord, String> {
    List<ReviewRecord> findByTaskIdOrderByCreatedAtDesc(String taskId);
}
