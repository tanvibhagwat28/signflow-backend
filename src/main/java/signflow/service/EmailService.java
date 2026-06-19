package com.signflow.service;

/**
 * Outbound email. Implementations must never throw on send failure in a
 * way that breaks the calling business transaction.
 */
public interface EmailService {

    void sendSignRequestEmail(String toEmail, String token, String documentName, String senderName);
}
