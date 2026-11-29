package com.library.controller;

import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.criteria.LoanSearchCriteria;
import com.library.model.enums.LoanStatus;
import com.library.service.LoanService;
import com.library.service.impl.LoanServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for {@code GET /loans/history}. The service enriches every loan with its
 * derived overdue flag and day count before the JSP renders the status badge.
 */
public class LoanHistoryServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "loans/history.jsp";

    private final LoanService loanService;

    public LoanHistoryServlet() {
        this(new LoanServiceImpl());
    }

    public LoanHistoryServlet(LoanService loanService) {
        this.loanService = loanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoanSearchCriteria criteria = new LoanSearchCriteria();
        try {
            applyFilters(request, criteria);
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            request.setAttribute("globalError", e.firstMessage());
        }
        if (criteria.getFromDate() != null && criteria.getToDate() != null
                && criteria.getFromDate().isAfter(criteria.getToDate())) {
            ValidationException rangeError =
                    new ValidationException("From date cannot be after the to date.");
            applyValidationErrors(request, response, rangeError);
            forward(request, response, VIEW);
            return;
        }

        request.setAttribute("criteria", criteria);
        try {
            request.setAttribute("activeMembers", loanService.getActiveMembers());
            request.setAttribute("loanPage", loanService.getBorrowingHistory(criteria));
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }

    private static void applyFilters(HttpServletRequest request, LoanSearchCriteria criteria) {
        Map<String, String> errors = new LinkedHashMap<>();
        criteria.setMemberId(RequestParams.integer(request, "memberId", errors));
        criteria.setStatus(RequestParams.enumValue(request, "status", LoanStatus.class, errors));
        criteria.setFromDate(RequestParams.date(request, "fromDate", errors));
        criteria.setToDate(RequestParams.date(request, "toDate", errors));
        criteria.setPage(RequestParams.page(request));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
