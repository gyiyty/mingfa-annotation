package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("search_sync_jobs")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SearchSyncJob extends BaseDocument {
    @Id private String id;
    @Indexed private String articleId;
    private DomainEnums.SyncOperation operation;
    @Indexed private DomainEnums.SyncStatus status;
    private int attempts;
    private String error;
    private Instant nextRetryAt;
}
