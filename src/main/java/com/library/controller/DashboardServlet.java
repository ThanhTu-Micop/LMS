package com.library.controller;

import com.library.exception.DataAccessException;
import com.library.service.DashboardService;
import com.library.service.impl.DashboardServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;

/**
 * Controller for {@code GET /dashboard}.
 *
 * <p>It loads the six metrics through the service layer and forwards to the JSP under
 * {@code WEB-INF}; the view is never reachable directly.
 */
public class DashboardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "dashboard.jsp";

    private final DashboardService dashboardService;

    public DashboardServlet() {
        this(new DashboardServiceImpl());
    }

    public DashboardServlet(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("dashboardStats", dashboardService.getStats(LocalDate.now()));
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }
}
