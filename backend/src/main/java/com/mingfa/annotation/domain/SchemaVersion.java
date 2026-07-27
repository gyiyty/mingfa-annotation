package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document("annotation_schemas")
@CompoundIndex(name = "schema_version", def = "{'name': 1, 'versionNo': 1}", unique = true)
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SchemaVersion extends BaseDocument {
    @Id private String id;
    private String name;
    private int versionNo;
    private boolean active;
    @Builder.Default private List<AnnotationFieldDefinition> fields = new ArrayList<>();
    private String createdBy;
}
