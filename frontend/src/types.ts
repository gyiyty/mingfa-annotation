export type Role = 'ADMIN' | 'ANNOTATOR'
export type TaskStatus = 'ASSIGNED' | 'IN_PROGRESS' | 'SUBMITTED' | 'APPROVED' | 'REJECTED' | 'CANCELLED'
export type AnnotationScope = 'DOCUMENT' | 'ARTICLE'
export type FieldType = 'TEXT' | 'TEXTAREA' | 'NUMBER' | 'DATE' | 'BOOLEAN' | 'SINGLE_SELECT' | 'MULTI_SELECT'

export interface Principal { id: string; username: string; displayName: string; role: Role; mustChangePassword: boolean }
export interface PageResponse<T> { items: T[]; page: number; size: number; total: number }
export interface User { id: string; username: string; displayName: string; role: Role; enabled: boolean; mustChangePassword: boolean; failedAttempts: number; lockedUntil?: string }
export interface Law { id: string; title: string; issuingAuthority: string; documentNumber?: string; effectiveDate?: string; status: 'DRAFT'|'PUBLISHED'|'ARCHIVED'; summary?: string; keywords: string[]; version?: number }
export interface Article { id: string; lawId: string; articleNo: string; heading?: string; content: string; orderIndex: number; path?: string; searchStatus: string; version?: number }
export interface FieldDefinition { key: string; label: string; type: FieldType; scope: AnnotationScope; required: boolean; description?: string; options: string[] }
export interface SchemaVersion { id: string; name: string; versionNo: number; active: boolean; fields: FieldDefinition[] }
export interface Task { id: string; name: string; lawId: string; lawTitle: string; assigneeId: string; assigneeName: string; schemaId: string; schemaName: string; schemaVersion: number; schemaSnapshot: FieldDefinition[]; status: TaskStatus; dueAt?: string; submittedAt?: string; reviewedAt?: string; version?: number }
export interface AnnotationRecord { id?: string; taskId: string; scope: AnnotationScope; targetId: string; values: Record<string, unknown>; draft: boolean; version?: number }
export interface Review { id: string; taskId: string; decision: 'APPROVE'|'REJECT'; comment?: string; reviewerName: string; createdAt: string }
export interface AuditEvent { id: string; actorName: string; action: string; targetType: string; targetId: string; detail?: string; ipAddress?: string; createdAt: string }
