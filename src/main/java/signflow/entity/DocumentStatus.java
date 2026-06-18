package com.signflow.entity;

/**
 * ================================================================
 * DocumentStatus – Document lifecycle states.
 * ================================================================
 */
public enum DocumentStatus {

    UPLOADED,
    PENDING_SIGNATURE,
    SIGNED,
    EXPIRED,
    DELETED
}
