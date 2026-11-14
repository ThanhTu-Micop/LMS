package com.library.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Default connection factory used by the service layer.
 */
public class DatabaseConnectionFactory implements ConnectionFactory {

    @Override
    public Connection open() throws SQLException {
        return DatabaseConnection.getConnection();
    }
}
