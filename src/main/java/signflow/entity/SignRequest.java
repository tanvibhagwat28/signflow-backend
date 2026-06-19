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
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ================================================================
 *  SignRequest entity — an invitation sent to a recipient to sign
 *  a document via a tokenised link.
 *
 *  Relationships:
 *   • Many requests → one document (@ManyToOne, required).
 *   • Many requests → one sender (@ManyToOne, required).
 *
 *  token is a UUID, unique, used in the public sign link.
 *  expiresAt defaults to creation time + app.sign-request.expiry-days (7).
 *  Extends BaseEntity → inherits createdAt / updatedAt auditing.
 * ================================================================
 */
@Entity
@Table(
        name = "sign_requests",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_sign_requests_token", columnNames = "token")
        },
        indexes = {
            @Index(name = "idx_sign_requests_document", columnList = "document_id"),
            @Index(name = "idx_sign_requests_recipient", columnList = "recipient_email"),
            @Index(name = "idx_sign_requests_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "document_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_sign_requests_document")
    )
    private Document document;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "sender_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_sign_requests_sender")
    )
    private User sender;

    @Column(name = "recipient_email", nullable = false, length = 150)
    private String recipientEmail;

    @Column(name = "token", nullable = false, unique = true, length = 100)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private RequestStatus status = RequestStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
