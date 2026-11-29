package com.library.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Creates a database connection. Production uses {@link DatabaseConnectionFactory};
 * tests can use a different implementation for the test database.
 */
public interface ConnectionFactory {

    Connection open() throws SQLException;
}
