package com.signflow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.signflow.entity.AuditLog;

/**
 * Data access for audit logs.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /** Audit history for a user, newest first. */
    List<AuditLog> findByUser_IdOrderByTimestampDesc(Long userId);
}
