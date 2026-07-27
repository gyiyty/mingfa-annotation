package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.*;
import com.mingfa.annotation.repository.*;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.web.ApiDtos;
import com.mingfa.annotation.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final AnnotationTaskRepository tasks;
    private final AnnotationRecordRepository annotations;
    private final ReviewRecordRepository reviews;
    private final LawDocumentRepository laws;
    private final LawArticleRepository articles;
    private final UserService users;
    private final SchemaService schemas;
    private final AuditService audit;
    private final TaskStatePolicy statePolicy;

    public Page<AnnotationTask> list(AuthPrincipal principal, DomainEnums.TaskStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(size, 1), 100));
        if (principal.role() == DomainEnums.Role.ANNOTATOR)
            return tasks.findByAssigneeIdAndDeletedFalse(principal.id(), pageable);
        return status == null ? tasks.findByDeletedFalse(pageable) : tasks.findByStatusAndDeletedFalse(status, pageable);
    }

    public AnnotationTask get(String id, AuthPrincipal principal) {
        AnnotationTask task = getEntity(id);
        enforceAccess(task, principal);
        return task;
    }

    public AnnotationTask create(ApiDtos.TaskCreateRequest request, AuthPrincipal actor, HttpServletRequest http) {
        LawDocument law = laws.findByIdAndDeletedFalse(request.lawId()).orElseThrow(() -> ApiException.notFound("法律不存在"));
        UserAccount assignee = users.getEntity(request.assigneeId());
        if (assignee.getRole() != DomainEnums.Role.ANNOTATOR || !assignee.isEnabled()) throw ApiException.badRequest("只能分配给已启用的标注员");
        SchemaVersion schema = schemas.get(request.schemaId());
        AnnotationTask saved = tasks.save(AnnotationTask.builder().name(request.name().trim()).lawId(law.getId()).lawTitle(law.getTitle())
                .assigneeId(assignee.getId()).assigneeName(assignee.getDisplayName()).schemaId(schema.getId()).schemaName(schema.getName())
                .schemaVersion(schema.getVersionNo()).schemaSnapshot(copy(schema.getFields())).status(DomainEnums.TaskStatus.ASSIGNED)
                .dueAt(request.dueAt()).createdBy(actor.username()).build());
        audit.record(actor, "TASK_ASSIGNED", "TASK", saved.getId(), saved.getName() + " -> " + assignee.getUsername(), http);
        return saved;
    }

    public AnnotationRecord save(String taskId, ApiDtos.AnnotationSaveRequest request, AuthPrincipal actor, HttpServletRequest http) {
        AnnotationTask task = get(taskId, actor);
        statePolicy.assertEditable(task.getStatus());
        validateTarget(task, request.scope(), request.targetId());
        validateKnownFields(task, request.scope(), request.values());
        AnnotationRecord record = annotations.findByTaskIdAndTargetIdAndScopeAndDeletedFalse(taskId, request.targetId(), request.scope())
                .orElseGet(() -> AnnotationRecord.builder().taskId(taskId).scope(request.scope()).targetId(request.targetId()).draft(true).build());
        if (request.version() != null && record.getVersion() != null && !Objects.equals(request.version(), record.getVersion()))
            throw ApiException.conflict("标注已在其他窗口更新");
        record.setValues(new LinkedHashMap<>(request.values())); record.setDraft(true); record.setUpdatedBy(actor.username());
        AnnotationRecord saved = annotations.save(record);
        DomainEnums.TaskStatus nextStatus = statePolicy.afterSave(task.getStatus());
        if (nextStatus != task.getStatus()) {
            task.setStatus(nextStatus); tasks.save(task);
        }
        audit.record(actor, "ANNOTATION_SAVED", "TASK", taskId, request.scope() + ":" + request.targetId(), http);
        return saved;
    }

    public AnnotationTask submit(String id, AuthPrincipal actor, HttpServletRequest http) {
        AnnotationTask task = get(id, actor);
        statePolicy.assertSubmittable(task.getStatus());
        List<AnnotationRecord> records = annotations.findByTaskIdAndDeletedFalse(id);
        validateRequired(task, records);
        records.forEach(record -> { record.setDraft(false); annotations.save(record); });
        task.setStatus(DomainEnums.TaskStatus.SUBMITTED); task.setSubmittedAt(Instant.now());
        AnnotationTask saved = tasks.save(task);
        audit.record(actor, "TASK_SUBMITTED", "TASK", id, task.getName(), http);
        return saved;
    }

    public AnnotationTask review(String id, ApiDtos.ReviewRequest request, AuthPrincipal actor, HttpServletRequest http) {
        AnnotationTask task = getEntity(id);
        statePolicy.assertReviewable(task.getStatus());
        if (request.decision() == DomainEnums.ReviewDecision.REJECT && (request.comment() == null || request.comment().isBlank()))
            throw ApiException.badRequest("退回时必须填写审核意见");
        reviews.save(ReviewRecord.builder().taskId(id).decision(request.decision()).comment(request.comment())
                .reviewerId(actor.id()).reviewerName(actor.displayName()).build());
        task.setStatus(statePolicy.afterReview(request.decision()));
        task.setReviewedAt(Instant.now());
        AnnotationTask saved = tasks.save(task);
        audit.record(actor, request.decision() == DomainEnums.ReviewDecision.APPROVE ? "TASK_APPROVED" : "TASK_REJECTED",
                "TASK", id, request.comment(), http);
        return saved;
    }

    public List<AnnotationRecord> records(String id, AuthPrincipal principal) { get(id, principal); return annotations.findByTaskIdAndDeletedFalse(id); }
    public List<ReviewRecord> reviews(String id, AuthPrincipal principal) { get(id, principal); return reviews.findByTaskIdOrderByCreatedAtDesc(id); }

    public AnnotationTask cancel(String id, AuthPrincipal actor, HttpServletRequest http) {
        AnnotationTask task = getEntity(id);
        statePolicy.assertCancellable(task.getStatus());
        task.setStatus(DomainEnums.TaskStatus.CANCELLED);
        AnnotationTask saved = tasks.save(task);
        audit.record(actor, "TASK_CANCELLED", "TASK", id, task.getName(), http);
        return saved;
    }

    public AnnotationTask getEntity(String id) { return tasks.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("任务不存在")); }

    private void enforceAccess(AnnotationTask task, AuthPrincipal principal) {
        if (principal.role() == DomainEnums.Role.ANNOTATOR && !task.getAssigneeId().equals(principal.id()))
            throw ApiException.forbidden("只能访问分配给自己的任务");
    }

    private void validateTarget(AnnotationTask task, DomainEnums.AnnotationScope scope, String targetId) {
        if (scope == DomainEnums.AnnotationScope.DOCUMENT && !task.getLawId().equals(targetId))
            throw ApiException.badRequest("文档级标注目标不属于当前任务");
        if (scope == DomainEnums.AnnotationScope.ARTICLE) {
            LawArticle article = articles.findByIdAndDeletedFalse(targetId).orElseThrow(() -> ApiException.notFound("条文不存在"));
            if (!task.getLawId().equals(article.getLawId())) throw ApiException.badRequest("条文不属于当前法律");
        }
    }

    private void validateKnownFields(AnnotationTask task, DomainEnums.AnnotationScope scope, Map<String, Object> values) {
        Set<String> allowed = task.getSchemaSnapshot().stream().filter(field -> field.getScope() == scope)
                .map(AnnotationFieldDefinition::getKey).collect(java.util.stream.Collectors.toSet());
        if (!allowed.containsAll(values.keySet())) throw ApiException.badRequest("标注中包含模板未定义字段");
    }

    private void validateRequired(AnnotationTask task, List<AnnotationRecord> records) {
        Map<String, AnnotationRecord> documents = new HashMap<>();
        Map<String, AnnotationRecord> articleRecords = new HashMap<>();
        records.forEach(record -> (record.getScope() == DomainEnums.AnnotationScope.DOCUMENT ? documents : articleRecords).put(record.getTargetId(), record));
        for (AnnotationFieldDefinition field : task.getSchemaSnapshot()) {
            if (!field.isRequired()) continue;
            if (field.getScope() == DomainEnums.AnnotationScope.DOCUMENT) {
                ensureValue(documents.get(task.getLawId()), field);
            } else {
                for (LawArticle article : articles.findByLawIdAndDeletedFalseOrderByOrderIndexAsc(task.getLawId()))
                    ensureValue(articleRecords.get(article.getId()), field);
            }
        }
    }

    private void ensureValue(AnnotationRecord record, AnnotationFieldDefinition field) {
        Object value = record == null ? null : record.getValues().get(field.getKey());
        if (value == null || (value instanceof String s && s.isBlank()) || (value instanceof Collection<?> c && c.isEmpty()))
            throw ApiException.badRequest("必填字段未完成：" + field.getLabel());
    }

    private List<AnnotationFieldDefinition> copy(List<AnnotationFieldDefinition> source) {
        return source.stream().map(field -> AnnotationFieldDefinition.builder().key(field.getKey()).label(field.getLabel())
                .type(field.getType()).scope(field.getScope()).required(field.isRequired()).description(field.getDescription())
                .options(field.getOptions() == null ? List.of() : List.copyOf(field.getOptions())).build()).toList();
    }
}
