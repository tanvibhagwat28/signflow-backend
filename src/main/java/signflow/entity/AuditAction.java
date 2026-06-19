package com.signflow.entity;

/**
 * Enumerates the auditable actions in SignFlow. The enum NAME is persisted
 * as the audit_logs.action string (kept as String on the entity per spec).
 */
public enum AuditAction {
    DOCUMENT_UPLOADED,
    DOCUMENT_DOWNLOADED,
    DOCUMENT_SIGNED,
    DOCUMENT_DELETED,
    SIGN_REQUEST_SENT
}
