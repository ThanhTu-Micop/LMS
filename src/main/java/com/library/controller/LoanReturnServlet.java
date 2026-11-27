package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.service.LoanService;
import com.library.service.impl.LoanServiceImpl;
import com.library.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for {@code GET/POST /loans/return}. GET lists active loans with their derived
 * overdue flags; POST records the return transaction and redirects to loan history.
 */
public class LoanReturnServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "loans/return.jsp";

    private final LoanService loanService;

    public LoanReturnServlet() {
        this(new LoanServiceImpl());
    }

    public LoanReturnServlet(LoanService loanService) {
        this.loanService = loanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            prepareForm(request, LocalDate.now());
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, String> errors = new LinkedHashMap<>();
        Integer loanId = RequestParams.integer(request, "loanId", errors);
        LocalDate returnDate = RequestParams.date(request, "returnDate", errors);
        if (loanId == null && !errors.containsKey("loanId")) {
            errors.put("loanId", "Select an active loan.");
        }

        LocalDate effectiveReturnDate = returnDate != null ? returnDate : LocalDate.now();
        try {
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            loanService.returnLoan(loanId, effectiveReturnDate);
            Flash.success(request, "Book returned successfully.");
            redirect(request, response, "/loans/history");
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            try {
                prepareForm(request, effectiveReturnDate);
            } catch (DataAccessException dataAccessException) {
                handleUnexpected(request, response, dataAccessException);
                return;
            }
            forward(request, response, VIEW);
        } catch (BusinessRuleException e) {
            handleBusinessRule(request, response, e);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
        }
    }

    private void prepareForm(HttpServletRequest request, LocalDate returnDate) {
        request.setAttribute("activeLoans", loanService.getActiveLoans());
        request.setAttribute("returnDate", returnDate);
        request.setAttribute("today", LocalDate.now());
    }
}
