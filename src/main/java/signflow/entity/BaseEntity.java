package com.signflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * ================================================================
 *  BaseEntity – Abstract Audit Base Class
 *
 *  Every entity extends this to automatically track:
 *   - createdAt  → set once on INSERT via @CreatedDate
 *   - updatedAt  → updated on every UPDATE via @LastModifiedDate
 *
 *  @EntityListeners(AuditingEntityListener.class) hooks into
 *  Spring Data JPA's auditing infrastructure enabled by
 *  @EnableJpaAuditing on SignFlowApplication.
 * ================================================================
 */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
