package com.signflow.exception;

/**
 * Thrown when PDF signing fails (corrupt PDF, I/O error, invalid page).
 * Mapped to HTTP 500 by GlobalExceptionHandler.
 */
public class DocumentSigningException extends RuntimeException {

    public DocumentSigningException(String message) {
        super(message);
    }

    public DocumentSigningException(String message, Throwable cause) {
        super(message, cause);
    }
}
