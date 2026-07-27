package com.mingfa.annotation.search;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

@Document(indexName = "legal-articles", createIndex = false)
@Setting(settingPath = "elasticsearch/legal-articles-settings.json")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SearchArticle {
    @Id private String id;
    @Field(type = FieldType.Keyword) private String lawId;
    @Field(type = FieldType.Text, analyzer = "smartcn") private String lawTitle;
    @Field(type = FieldType.Keyword) private String issuingAuthority;
    @Field(type = FieldType.Keyword) private String articleNo;
    @Field(type = FieldType.Text, analyzer = "smartcn") private String heading;
    @Field(type = FieldType.Text, analyzer = "smartcn") private String content;
    @Field(type = FieldType.Integer) private int orderIndex;
}
