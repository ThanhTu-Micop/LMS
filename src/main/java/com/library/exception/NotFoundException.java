package com.library.exception;

/**
 * A requested entity does not exist.
 *
 * <p>The controller normally maps this to HTTP 404 so that a stale link does not render a
 * form with silently missing data.
 */
public class NotFoundException extends LibraryException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
