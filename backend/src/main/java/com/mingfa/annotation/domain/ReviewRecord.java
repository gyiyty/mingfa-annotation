package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("reviews")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ReviewRecord {
    @Id private String id;
    @Indexed private String taskId;
    private DomainEnums.ReviewDecision decision;
    private String comment;
    private String reviewerId;
    private String reviewerName;
    @CreatedDate private Instant createdAt;
}
