package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.SchemaVersion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SchemaVersionRepository extends MongoRepository<SchemaVersion, String> {
    List<SchemaVersion> findByDeletedFalseOrderByNameAscVersionNoDesc();
    Optional<SchemaVersion> findByIdAndDeletedFalse(String id);
    int countByNameAndDeletedFalse(String name);
}
