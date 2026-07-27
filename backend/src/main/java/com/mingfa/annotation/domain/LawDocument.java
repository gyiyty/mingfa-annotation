package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document("laws")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class LawDocument extends BaseDocument {
    @Id private String id;
    @Indexed private String title;
    @Indexed private String issuingAuthority;
    private String documentNumber;
    private LocalDate effectiveDate;
    private DomainEnums.LawStatus status;
    private String summary;
    @Builder.Default private List<String> keywords = new ArrayList<>();
    private String createdBy;
}
