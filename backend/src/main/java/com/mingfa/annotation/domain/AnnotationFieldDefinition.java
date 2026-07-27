package com.mingfa.annotation.domain;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class AnnotationFieldDefinition {
    private String key;
    private String label;
    private DomainEnums.FieldType type;
    private DomainEnums.AnnotationScope scope;
    private boolean required;
    private String description;
    @Builder.Default private List<String> options = new ArrayList<>();
}
