package com.library.util;

import com.library.config.AppConfig;
import com.library.exception.DataAccessException;

/**
 * Translates PostgreSQL SQLState values into user-safe outcome categories.
 *
 * <p>Raw {@link DataAccessException} messages include SQL context and must never be shown
 * to the user. Services use these predicates to turn a constraint violation into a
 * field-specific validation error or a business-rule message.
 */
public final class SqlStateMapper {

    private SqlStateMapper() {
    }

    public static boolean isUniqueViolation(DataAccessException e) {
        return hasState(e, AppConfig.SQLSTATE_UNIQUE_VIOLATION);
    }

    public static boolean isForeignKeyViolation(DataAccessException e) {
        return hasState(e, AppConfig.SQLSTATE_FOREIGN_KEY_VIOLATION);
    }

    public static boolean isCheckViolation(DataAccessException e) {
        return hasState(e, AppConfig.SQLSTATE_CHECK_VIOLATION);
    }

    /**
     * Returns a friendly fallback message for a database failure without exposing SQL.
     */
    public static String friendlyMessage(DataAccessException e, String fallback) {
        if (isUniqueViolation(e)) {
            return "A record with the same unique value already exists.";
        }
        if (isForeignKeyViolation(e)) {
            return "This record is still referenced by other data and cannot be changed.";
        }
        if (isCheckViolation(e)) {
            return "The submitted values do not satisfy the stored data rules.";
        }
        return fallback;
    }

    private static boolean hasState(DataAccessException e, String expected) {
        return e != null && expected.equals(e.getSqlState());
    }
}
