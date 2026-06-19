package com.signflow.service;

import com.signflow.entity.AuditAction;
import com.signflow.entity.User;

/**
 * Writes audit log entries. IP address is resolved automatically from
 * the current request context.
 */
public interface AuditService {

    void record(AuditAction action, User user, String details);
}
