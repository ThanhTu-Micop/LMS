package com.library.controller;

import com.library.exception.DataAccessException;
import com.library.model.criteria.LoanSearchCriteria;
import com.library.service.LoanService;
import com.library.service.impl.LoanServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Controller for {@code GET /loans/overdue}. The service forces {@code overdueOnly = true}
 * and sets {@code today} explicitly before querying, then fills the day count for the view.
 */
public class LoanOverdueServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "loans/overdue.jsp";

    private final LoanService loanService;

    public LoanOverdueServlet() {
        this(new LoanServiceImpl());
    }

    public LoanOverdueServlet(LoanService loanService) {
        this.loanService = loanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoanSearchCriteria criteria = new LoanSearchCriteria();
        criteria.setPage(RequestParams.page(request));
        try {
            request.setAttribute("overduePage", loanService.getOverdueLoans(criteria));
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }
}
