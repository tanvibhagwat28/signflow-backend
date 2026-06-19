package com.signflow.entity;

/**
 * Lifecycle of a SignRequest (a request sent to a recipient to sign a document).
 * Stored as STRING in the sign_requests table.
 */
public enum RequestStatus {
    PENDING,
    SIGNED,
    REJECTED,
    EXPIRED
}
