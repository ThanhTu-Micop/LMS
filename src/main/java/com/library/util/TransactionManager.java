package com.library.util;

import com.library.config.ConnectionFactory;
import com.library.config.DatabaseConnection;
import com.library.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Opens one JDBC connection per unit of work, owns the transaction boundary, and closes the
 * connection again.
 *
 * <p>The architecture rule is that the service layer, not the DAO layer, decides when to
 * commit or roll back. DAOs receive this connection and never call {@code commit},
 * {@code rollback}, or {@code close}.
 *
 * <p>Runtime exceptions (including {@code ValidationException},
 * {@code BusinessRuleException}, and {@code DataAccessException}) roll the transaction back
 * and propagate unchanged so the controller can map them to a form error or an HTTP status.
 */
public final class TransactionManager {

    private TransactionManager() {
    }

    /** Work executed inside an open transaction. */
    @FunctionalInterface
    public interface TransactionCallback<T> {
        T execute(Connection connection) throws SQLException;
    }

    /**
     * Runs {@code callback} inside a transaction and returns its result.
     *
     * @param callback work that uses the supplied connection
     * @param <T>      result type
     * @return the callback result after a successful commit
     * @throws DataAccessException when the connection cannot be opened, the commit fails,
     *                             or the callback throws a checked {@link SQLException}
     */
    public static <T> T inTransaction(TransactionCallback<T> callback) {
        return inTransaction(() -> DatabaseConnection.getConnection(), callback);
    }

    /**
     * Runs {@code callback} inside a transaction using connections from {@code connectionFactory}.
     *
     * @param connectionFactory supplies one connection per transaction
     * @param callback          work that uses the supplied connection
     * @param <T>               result type
     * @return the callback result after a successful commit
     * @throws DataAccessException when the connection cannot be opened, the commit fails,
     *                             or the callback throws a checked {@link SQLException}
     */
    public static <T> T inTransaction(ConnectionFactory connectionFactory,
                                      TransactionCallback<T> callback) {
        if (connectionFactory == null) {
            throw new IllegalArgumentException("connectionFactory must not be null");
        }
        if (callback == null) {
            throw new IllegalArgumentException("callback must not be null");
        }
        try (Connection connection = connectionFactory.open()) {
            connection.setAutoCommit(false);
            try {
                T result = callback.execute(connection);
                connection.commit();
                return result;
            } catch (RuntimeException | Error e) {
                rollback(connection, e);
                throw e;
            } catch (SQLException e) {
                rollback(connection, e);
                throw new DataAccessException("Transaction failed and was rolled back", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database transaction", e);
        }
    }

    private static void rollback(Connection connection, Throwable cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            cause.addSuppressed(rollbackFailure);
        }
    }
}
