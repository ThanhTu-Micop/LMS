package com.library.util;

import com.library.config.AppConfig;
import com.library.exception.DataAccessException;

/**
 * Checks PostgreSQL SQLState values so services can show friendly messages.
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

    private static boolean hasState(DataAccessException e, String expected) {
        return e != null && expected.equals(e.getSqlState());
    }
}
