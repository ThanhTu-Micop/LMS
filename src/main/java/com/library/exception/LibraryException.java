package com.library.exception;

/**
 * Base runtime exception for service and controller failures that are safe to translate
 * into a user-facing message.
 *
 * <p>It is deliberately separate from {@link DataAccessException}: database failures carry
 * SQL details and must never be shown to the user, while this hierarchy represents
 * validation, business-rule, and not-found conditions.
 */
public class LibraryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
