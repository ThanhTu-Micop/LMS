package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.Loan;
import com.library.service.LoanService;
import com.library.service.impl.LoanServiceImpl;
import com.library.service.policy.LoanPolicy;
import com.library.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for {@code GET/POST /loans/borrow}.
 *
 * <p>GET lists active members and available copies. POST validates the request, lets the
 * service perform the transaction, and redirects to loan history. The due date is never
 * accepted from the client; it is derived from the loan date by the service policy.
 */
public class LoanBorrowServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "loans/borrow.jsp";

    private final LoanService loanService;

    public LoanBorrowServlet() {
        this(new LoanServiceImpl());
    }

    public LoanBorrowServlet(LoanService loanService) {
        this.loanService = loanService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LocalDate loanDate = LocalDate.now();
        Map<String, String> ignoredErrors = new LinkedHashMap<>();
        LocalDate requested = RequestParams.date(request, "loanDate", ignoredErrors);
        if (requested != null) {
            loanDate = requested;
        }
        try {
            prepareForm(request, loanDate);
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
        Integer memberId = RequestParams.integer(request, "memberId", errors);
        Integer copyId = RequestParams.integer(request, "copyId", errors);
        LocalDate loanDate = RequestParams.date(request, "loanDate", errors);
        if (memberId == null && !errors.containsKey("memberId")) {
            errors.put("memberId", "Select an active member.");
        }
        if (copyId == null && !errors.containsKey("copyId")) {
            errors.put("copyId", "Select an available copy.");
        }

        LocalDate effectiveLoanDate = loanDate != null ? loanDate : LocalDate.now();
        try {
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            Loan loan = loanService.borrowBook(memberId, copyId, effectiveLoanDate);
            Flash.success(request, "Book borrowed successfully. Due date: " + loan.getDueDate() + ".");
            redirect(request, response, "/loans/history");
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            try {
                prepareForm(request, effectiveLoanDate);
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

    private void prepareForm(HttpServletRequest request, LocalDate loanDate) {
        request.setAttribute("activeMembers", loanService.getActiveMembers());
        request.setAttribute("availableCopies", loanService.getAvailableCopies());
        request.setAttribute("loanDate", loanDate);
        request.setAttribute("today", LocalDate.now());
        request.setAttribute("dueDate", LoanPolicy.dueDate(loanDate));
    }
}
