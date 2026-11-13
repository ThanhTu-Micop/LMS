package com.library.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Input validation failure with optional per-field messages.
 *
 * <p>The controller exposes {@link #getFieldErrors()} as {@code fieldErrors} and
 * {@link #getGlobalErrors()} as {@code globalErrors}, then forwards back to the form so the
 * JSP can render each message next to its input.
 */
public class ValidationException extends LibraryException {

    private static final long serialVersionUID = 1L;

    private final Map<String, String> fieldErrors = new LinkedHashMap<>();
    private final List<String> globalErrors = new ArrayList<>();

    /** Creates a validation failure that is not tied to a single field. */
    public ValidationException(String message) {
        super(message);
        globalErrors.add(message);
    }

    /** Creates a validation failure for one field. */
    public ValidationException(String field, String message) {
        super(message);
        fieldErrors.put(field, message);
    }

    /** Creates a validation failure from a prepared field-error map. */
    public ValidationException(Map<String, String> fieldErrors) {
        super("Validation failed");
        if (fieldErrors != null) {
            this.fieldErrors.putAll(fieldErrors);
        }
    }

    public Map<String, String> getFieldErrors() {
        return Collections.unmodifiableMap(fieldErrors);
    }

    public List<String> getGlobalErrors() {
        return Collections.unmodifiableList(globalErrors);
    }

    public boolean hasFieldErrors() {
        return !fieldErrors.isEmpty();
    }

    public ValidationException addFieldError(String field, String message) {
        fieldErrors.put(field, message);
        return this;
    }

    public ValidationException addGlobalError(String message) {
        globalErrors.add(message);
        return this;
    }

    /**
     * Returns the first user-facing message, preferring field errors.
     */
    public String firstMessage() {
        if (!fieldErrors.isEmpty()) {
            return fieldErrors.values().iterator().next();
        }
        if (!globalErrors.isEmpty()) {
            return globalErrors.get(0);
        }
        return getMessage();
    }
}
