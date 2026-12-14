package com.riskguard.exception;

/** Mapped to HTTP 409 by {@link GlobalExceptionHandler}. */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
