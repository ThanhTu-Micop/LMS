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
import java.util.Objects;

/**
 * Default {@link DashboardService} implementation.
 *
 * <p>The service owns the JDBC connection even for a read-only operation, keeps the
 * controller independent of JDBC, and supplies an explicit reference date so the overdue
 * metric is deterministic.
 */
public class DashboardServiceImpl implements DashboardService {

    private final DashboardDAO dashboardDAO;

    public DashboardServiceImpl() {
        this(new JdbcDashboardDAO());
    }

    public DashboardServiceImpl(DashboardDAO dashboardDAO) {
        this.dashboardDAO = Objects.requireNonNull(dashboardDAO, "dashboardDAO must not be null");
    }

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
