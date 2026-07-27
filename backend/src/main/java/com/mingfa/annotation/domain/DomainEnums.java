package com.mingfa.annotation.domain;

public final class DomainEnums {
    private DomainEnums() {}

    public enum Role { ADMIN, ANNOTATOR }
    public enum LawStatus { DRAFT, PUBLISHED, ARCHIVED }
    public enum SearchStatus { PENDING, INDEXED, FAILED }
    public enum FieldType { TEXT, TEXTAREA, NUMBER, DATE, BOOLEAN, SINGLE_SELECT, MULTI_SELECT }
    public enum AnnotationScope { DOCUMENT, ARTICLE }
    public enum TaskStatus { ASSIGNED, IN_PROGRESS, SUBMITTED, APPROVED, REJECTED, CANCELLED }
    public enum ReviewDecision { APPROVE, REJECT }
    public enum SyncOperation { UPSERT, DELETE }
    public enum SyncStatus { PENDING, COMPLETED, FAILED }
}
