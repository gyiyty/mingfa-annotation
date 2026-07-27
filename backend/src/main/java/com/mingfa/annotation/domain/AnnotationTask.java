package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document("annotation_tasks")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class AnnotationTask extends BaseDocument {
    @Id private String id;
    private String name;
    @Indexed private String lawId;
    private String lawTitle;
    @Indexed private String assigneeId;
    private String assigneeName;
    private String schemaId;
    private String schemaName;
    private int schemaVersion;
    @Builder.Default private List<AnnotationFieldDefinition> schemaSnapshot = new ArrayList<>();
    @Indexed private DomainEnums.TaskStatus status;
    private Instant dueAt;
    private Instant submittedAt;
    private Instant reviewedAt;
    private String createdBy;
}
