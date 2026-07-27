package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("audit_events")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class AuditEvent {
    @Id private String id;
    private String actorId;
    @Indexed private String actorName;
    @Indexed private String action;
    private String targetType;
    private String targetId;
    private String detail;
    private String ipAddress;
    @CreatedDate @Indexed private Instant createdAt;
}
