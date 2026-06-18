package com.signflow.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ================================================================ Document
 * Entity
 *
 * Stores PDF metadata in MySQL. The actual file bytes are stored on disk by
 * FileStorageService; storedFileName links the two.
 *
 * Key Design Decisions: ───────────────────── • Extends BaseEntity → inherits
 * createdAt / updatedAt auditing. • uploadedBy is a LAZY @ManyToOne FK to
 * users(id) — proper relational ownership, enabling owner/admin access checks.
 * • status stored as STRING enum (readable in DB), defaults DRAFT. • deleted
 * flag supports SOFT delete (record is never removed). • Java field `size` →
 * column `file_size` (clearer column name).
 * ================================================================
 */
@Entity
@Table(
        name = "documents",
        indexes = {
            @Index(name = "idx_documents_uploaded_by", columnList = "uploaded_by"),
            @Index(name = "idx_documents_status", columnList = "status"),
            @Index(name = "idx_documents_deleted", columnList = "deleted")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Display + File Identity ────────────────────────────────
    @Column(name = "file_name", nullable = false, length = 255)
    private String name;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String storedFileName;

    @Column(name = "content_type", length = 255)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private Long size;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime uploadDate;

    // ── Ownership (FK → users.id) ──────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "uploaded_by",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_documents_uploaded_by")
    )
    private User uploadedBy;

    // ── Lifecycle ──────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private DocumentStatus status = DocumentStatus.UPLOADED;

    // ── Soft Delete ────────────────────────────────────────────
    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private boolean deleted = false;
}
