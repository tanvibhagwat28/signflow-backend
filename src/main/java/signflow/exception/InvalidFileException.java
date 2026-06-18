package com.signflow.exception;

/**
 * Thrown when an uploaded file fails validation (not a PDF, empty,
 * or exceeds the size limit). Mapped to HTTP 400 by the handler.
 */
public class InvalidFileException extends RuntimeException {

    public InvalidFileException(String message) {
        super(message);
    }
}
