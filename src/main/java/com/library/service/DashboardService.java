package com.library.service;

import com.library.model.DashboardStats;

import java.time.LocalDate;

/**
 * Read-only service for the dashboard metrics.
 */
public interface DashboardService {

    /**
     * Returns the six dashboard metrics computed as of {@code today}.
     *
     * @param today reference date for the overdue metric; must not be {@code null}
     */
    DashboardStats getStats(LocalDate today);
}
