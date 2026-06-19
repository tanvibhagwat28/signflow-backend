package com.signflow.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * ================================================================
 *  Signature entity.
 *
 *  Two roles, one table:
 *   • An UPLOADED signature image — created by POST /signatures/upload.
 *     document / pageNumber / coordinates / signedAt are NULL (the image
 *     exists but has not been placed on a document yet).
 *   • A PLACED signature — created by POST /documents/{id}/sign. All
 *     placement fields (document, page, x, y, signedAt) are populated.
 *
 *  Relationships:
 *   • Many signatures → one document (@ManyToOne, nullable until placed).
 *   • Many signatures → one signer (@ManyToOne, required).
 *
 *  Extends BaseEntity → inherits createdAt / updatedAt auditing.
 * ================================================================
 */
@Entity
@Table(
        name = "signatures",
        indexes = {
            @Index(name = "idx_signatures_document", columnList = "document_id"),
            @Index(name = "idx_signatures_signer", columnList = "signer_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Signature extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Document (NULL until the signature is placed) ──────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "document_id",
            foreignKey = @ForeignKey(name = "fk_signatures_document")
    )
    private Document document;

    // ── Signer (required) ──────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "signer_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_signatures_signer")
    )
    private User signer;

    // ── Image asset ────────────────────────────────────────────
    @Column(name = "signature_image_path", nullable = false, length = 500)
    private String signatureImagePath;

    // ── Placement (NULL until placed) ──────────────────────────
    @Column(name = "page_number")
    private Integer pageNumber;

    @Column(name = "x_coordinate")
    private Float xCoordinate;

    @Column(name = "y_coordinate")
    private Float yCoordinate;

    @Column(name = "signed_at")
    private LocalDateTime signedAt;
}
