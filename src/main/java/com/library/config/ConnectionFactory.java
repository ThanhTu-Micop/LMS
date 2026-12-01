package com.library.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Creates a database connection. Production uses {@link DatabaseConnectionFactory};
 * callers can supply a different implementation when needed.
 */
public interface ConnectionFactory {

    Connection open() throws SQLException;
}
