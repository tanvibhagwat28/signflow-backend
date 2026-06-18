package com.signflow.exception;

/**
 * Thrown on disk I/O failures while storing or reading files.
 * Mapped to HTTP 500 by the handler.
 */
public class FileStorageException extends RuntimeException {

    public FileStorageException(String message) {
        super(message);
    }

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
