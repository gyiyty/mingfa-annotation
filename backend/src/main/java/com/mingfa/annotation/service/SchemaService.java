package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.AnnotationFieldDefinition;
import com.mingfa.annotation.domain.SchemaVersion;
import com.mingfa.annotation.repository.SchemaVersionRepository;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.web.ApiDtos;
import com.mingfa.annotation.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SchemaService {
    private final SchemaVersionRepository repository;
    private final AuditService audit;

    public List<SchemaVersion> list() { return repository.findByDeletedFalseOrderByNameAscVersionNoDesc(); }
    public SchemaVersion get(String id) { return repository.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("标注模板不存在")); }

    public SchemaVersion create(ApiDtos.SchemaRequest request, AuthPrincipal actor, HttpServletRequest http) {
        validate(request.fields());
        int version = repository.countByNameAndDeletedFalse(request.name()) + 1;
        SchemaVersion saved = repository.save(SchemaVersion.builder().name(request.name().trim()).versionNo(version)
                .active(request.active()).fields(copy(request.fields())).createdBy(actor.username()).build());
        audit.record(actor, "SCHEMA_CREATED", "SCHEMA", saved.getId(), saved.getName() + " v" + version, http);
        return saved;
    }

    public void delete(String id, AuthPrincipal actor, HttpServletRequest http) {
        SchemaVersion schema = get(id); schema.setDeleted(true); repository.save(schema);
        audit.record(actor, "SCHEMA_DELETED", "SCHEMA", id, schema.getName(), http);
    }

    private void validate(List<AnnotationFieldDefinition> fields) {
        Set<String> keys = new HashSet<>();
        for (AnnotationFieldDefinition field : fields) {
            if (field.getKey() == null || !field.getKey().matches("[a-z][a-zA-Z0-9_]{1,39}"))
                throw ApiException.badRequest("字段 key 必须以小写字母开头且只能包含字母、数字、下划线");
            if (!keys.add(field.getKey())) throw ApiException.badRequest("字段 key 不能重复：" + field.getKey());
            if (field.getLabel() == null || field.getLabel().isBlank()) throw ApiException.badRequest("字段名称不能为空");
            if ((field.getType() == com.mingfa.annotation.domain.DomainEnums.FieldType.SINGLE_SELECT ||
                    field.getType() == com.mingfa.annotation.domain.DomainEnums.FieldType.MULTI_SELECT) &&
                    (field.getOptions() == null || field.getOptions().isEmpty())) throw ApiException.badRequest("选择字段必须设置选项");
        }
    }

    private List<AnnotationFieldDefinition> copy(List<AnnotationFieldDefinition> source) {
        return source.stream().map(field -> AnnotationFieldDefinition.builder().key(field.getKey()).label(field.getLabel())
                .type(field.getType()).scope(field.getScope()).required(field.isRequired()).description(field.getDescription())
                .options(field.getOptions() == null ? List.of() : List.copyOf(field.getOptions())).build()).toList();
    }
}
