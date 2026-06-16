package com.signflow.entity;

/**
 * ================================================================
 *  Role Enum – Role-Based Access Control
 *
 *  ROLE_USER  → Standard user who can upload docs, sign, share.
 *  ROLE_ADMIN → Platform administrator with full access.
 *
 *  Spring Security expects the "ROLE_" prefix convention when
 *  using hasRole(). We store the full name in the DB.
 * ================================================================
 */
public enum Role {
    ROLE_USER,
    ROLE_ADMIN
}
