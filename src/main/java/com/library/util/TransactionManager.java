package com.library.util;

import com.library.config.ConnectionFactory;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Small helper for JDBC transactions.
 *
 * <p>The service opens a connection, turns auto-commit off, and calls commit or rollback.
 * The connection is always closed in a finally block by the service.
 */
public final class TransactionManager {

    private TransactionManager() {
    }

    public static Connection begin(ConnectionFactory connectionFactory) throws SQLException {
        Connection connection = connectionFactory.open();
        try {
            connection.setAutoCommit(false);
            return connection;
        } catch (SQLException e) {
            close(connection);
            throw e;
        }
    }

    public static void commit(Connection connection) throws SQLException {
        if (connection != null) {
            connection.commit();
        }
    }

    public static void rollback(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException e) {
                // Keep the original exception; the rollback error is not useful to the user.
            }
        }
    }

    public static void close(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                // Ignore close errors.
            }
        }
    }
}
