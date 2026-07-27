package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.*;
import com.mingfa.annotation.repository.*;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.web.ApiDtos;
import com.mingfa.annotation.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock AnnotationTaskRepository tasks;
    @Mock AnnotationRecordRepository annotations;
    @Mock ReviewRecordRepository reviews;
    @Mock LawDocumentRepository laws;
    @Mock LawArticleRepository articles;
    @Mock UserService users;
    @Mock SchemaService schemas;
    @Mock AuditService audit;
    @Mock HttpServletRequest request;
    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(tasks, annotations, reviews, laws, articles, users, schemas, audit, new TaskStatePolicy());
    }

    @Test
    void annotatorCannotReadAnotherUsersTask() {
        AnnotationTask task = task(DomainEnums.TaskStatus.ASSIGNED, false);
        task.setAssigneeId("other");
        when(tasks.findByIdAndDeletedFalse("t1")).thenReturn(Optional.of(task));
        assertEquals("FORBIDDEN", assertThrows(ApiException.class,
                () -> service.get("t1", annotator())).getCode());
    }

    @Test
    void firstAutosaveMovesAssignedTaskToInProgress() {
        AnnotationTask task = task(DomainEnums.TaskStatus.ASSIGNED, false);
        when(tasks.findByIdAndDeletedFalse("t1")).thenReturn(Optional.of(task));
        when(annotations.findByTaskIdAndTargetIdAndScopeAndDeletedFalse(
                "t1", "l1", DomainEnums.AnnotationScope.DOCUMENT)).thenReturn(Optional.empty());
        when(annotations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(tasks.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        ApiDtos.AnnotationSaveRequest save = new ApiDtos.AnnotationSaveRequest(
                DomainEnums.AnnotationScope.DOCUMENT, "l1", Map.of("topic", "数据安全"), null);

        AnnotationRecord record = service.save("t1", save, annotator(), request);

        assertTrue(record.isDraft());
        assertEquals("annotator", record.getUpdatedBy());
        assertEquals(DomainEnums.TaskStatus.IN_PROGRESS, task.getStatus());
        verify(audit).record(eq(annotator()), eq("ANNOTATION_SAVED"), eq("TASK"), eq("t1"), anyString(), eq(request));
    }

    @Test
    void completeRequiredValuesCanBeSubmitted() {
        AnnotationTask task = task(DomainEnums.TaskStatus.IN_PROGRESS, true);
        AnnotationRecord record = AnnotationRecord.builder().taskId("t1").scope(DomainEnums.AnnotationScope.DOCUMENT)
                .targetId("l1").values(Map.of("topic", "数据安全")).draft(true).build();
        when(tasks.findByIdAndDeletedFalse("t1")).thenReturn(Optional.of(task));
        when(annotations.findByTaskIdAndDeletedFalse("t1")).thenReturn(List.of(record));
        when(tasks.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AnnotationTask submitted = service.submit("t1", annotator(), request);

        assertEquals(DomainEnums.TaskStatus.SUBMITTED, submitted.getStatus());
        assertFalse(record.isDraft());
        assertNotNull(submitted.getSubmittedAt());
    }

    @Test
    void missingRequiredValuesPreventSubmission() {
        AnnotationTask task = task(DomainEnums.TaskStatus.IN_PROGRESS, true);
        when(tasks.findByIdAndDeletedFalse("t1")).thenReturn(Optional.of(task));
        when(annotations.findByTaskIdAndDeletedFalse("t1")).thenReturn(List.of());
        assertThrows(ApiException.class, () -> service.submit("t1", annotator(), request));
        verify(tasks, never()).save(any());
    }

    @Test
    void administratorCanApproveSubmittedTask() {
        AnnotationTask task = task(DomainEnums.TaskStatus.SUBMITTED, false);
        when(tasks.findByIdAndDeletedFalse("t1")).thenReturn(Optional.of(task));
        when(tasks.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AnnotationTask reviewed = service.review("t1",
                new ApiDtos.ReviewRequest(DomainEnums.ReviewDecision.APPROVE, "复核通过"), admin(), request);

        assertEquals(DomainEnums.TaskStatus.APPROVED, reviewed.getStatus());
        assertNotNull(reviewed.getReviewedAt());
        verify(reviews).save(any());
    }

    @Test
    void rejectionRequiresAReviewComment() {
        AnnotationTask task = task(DomainEnums.TaskStatus.SUBMITTED, false);
        when(tasks.findByIdAndDeletedFalse("t1")).thenReturn(Optional.of(task));
        assertThrows(ApiException.class, () -> service.review("t1",
                new ApiDtos.ReviewRequest(DomainEnums.ReviewDecision.REJECT, " "), admin(), request));
        verify(reviews, never()).save(any());
    }

    private AnnotationTask task(DomainEnums.TaskStatus status, boolean required) {
        AnnotationFieldDefinition field = AnnotationFieldDefinition.builder().key("topic").label("主题")
                .type(DomainEnums.FieldType.TEXT).scope(DomainEnums.AnnotationScope.DOCUMENT).required(required).build();
        return AnnotationTask.builder().id("t1").name("测试任务").lawId("l1").assigneeId("u1")
                .schemaSnapshot(List.of(field)).status(status).build();
    }

    private AuthPrincipal annotator() {
        return new AuthPrincipal("u1", "annotator", "标注员", DomainEnums.Role.ANNOTATOR, false);
    }

    private AuthPrincipal admin() {
        return new AuthPrincipal("a1", "admin", "管理员", DomainEnums.Role.ADMIN, false);
    }
}
