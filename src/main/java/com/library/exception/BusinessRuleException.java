package com.library.exception;

/**
 * A request is syntactically valid but violates a business rule.
 *
 * <p>Examples: borrowing an unavailable copy, returning an already returned loan, or
 * deactivating a member who still has active loans.
 */
public class BusinessRuleException extends LibraryException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }

    public BusinessRuleException(String message, Throwable cause) {
        super(message, cause);
    }
}
