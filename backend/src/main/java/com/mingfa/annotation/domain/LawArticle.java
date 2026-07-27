package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("articles")
@CompoundIndex(name = "law_order", def = "{'lawId': 1, 'orderIndex': 1}", unique = true)
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class LawArticle extends BaseDocument {
    @Id private String id;
    @Indexed private String lawId;
    private String articleNo;
    private String heading;
    private String content;
    private int orderIndex;
    private String path;
    private DomainEnums.SearchStatus searchStatus;
}
