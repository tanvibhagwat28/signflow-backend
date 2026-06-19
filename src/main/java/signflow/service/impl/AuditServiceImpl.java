package com.signflow.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.signflow.entity.AuditAction;
import com.signflow.entity.AuditLog;
import com.signflow.entity.User;
import com.signflow.repository.AuditLogRepository;
import com.signflow.service.AuditService;
import com.signflow.util.ClientInfoUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Persists audit entries. Runs in REQUIRES_NEW so an audit write neither
 * participates in nor rolls back the business transaction that triggered it.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditAction action, User user, String details) {
        try {
            AuditLog entry = AuditLog.builder()
                    .user(user)
                    .action(action.name())
                    .details(details)
                    .ipAddress(ClientInfoUtil.getClientIp())
                    .timestamp(LocalDateTime.now())
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception ex) {
            // Auditing must never break the primary operation.
            log.warn("Failed to write audit log for action {}: {}", action, ex.getMessage());
        }
    }
}
