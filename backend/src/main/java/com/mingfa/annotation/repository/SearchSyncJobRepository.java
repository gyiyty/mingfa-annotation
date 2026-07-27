package com.mingfa.annotation.repository;

import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.domain.SearchSyncJob;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface SearchSyncJobRepository extends MongoRepository<SearchSyncJob, String> {
    List<SearchSyncJob> findTop50ByStatusAndNextRetryAtBeforeOrderByCreatedAtAsc(
            DomainEnums.SyncStatus status, Instant instant);
}
