package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.HashMap;
import java.util.Map;

@Document("annotations")
@CompoundIndex(name = "task_target_scope", def = "{'taskId': 1, 'targetId': 1, 'scope': 1}", unique = true)
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class AnnotationRecord extends BaseDocument {
    @Id private String id;
    private String taskId;
    private DomainEnums.AnnotationScope scope;
    private String targetId;
    @Builder.Default private Map<String, Object> values = new HashMap<>();
    private boolean draft;
    private String updatedBy;
}
