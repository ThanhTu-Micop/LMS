package com.library.service.impl;

import com.library.config.DatabaseConnection;
import com.library.dao.DashboardDAO;
import com.library.dao.jdbc.JdbcDashboardDAO;
import com.library.exception.DataAccessException;
import com.library.model.DashboardStats;
import com.library.service.DashboardService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Dashboard statistics service.
 */
public class DashboardServiceImpl implements DashboardService {

    private final DashboardDAO dashboardDAO = new JdbcDashboardDAO();

    @Override
    public DashboardStats getStats(LocalDate today) {
        LocalDate referenceDate = today != null ? today : LocalDate.now();
        try (Connection connection = DatabaseConnection.getConnection()) {
            return dashboardDAO.getStats(connection, referenceDate);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection for dashboard stats", e);
        }
    }
}
