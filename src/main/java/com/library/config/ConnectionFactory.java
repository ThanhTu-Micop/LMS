package com.library.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Supplies JDBC connections to the service layer.
 *
 * <p>Production code uses {@link DatabaseConnection#getConnection()}. Tests can inject a
 * factory that points at {@code library_test}, so service integration tests never touch the
 * development database.
 */
@FunctionalInterface
public interface ConnectionFactory {

    Connection open() throws SQLException;
}
