package com.library.service;

import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.Page;
import com.library.model.criteria.LoanSearchCriteria;

import java.time.LocalDate;
import java.util.List;

/**
 * Business operations for borrowing, returning, and loan reporting.
 *
 * <p>The service is the only layer that computes {@code Loan.overdue} and
 * {@code Loan.daysOverdue}; DAO reads deliberately leave those fields unset. Every returned
 * loan page is enriched before the controller forwards it to the JSP.
 */
public interface LoanService {

    /**
     * Returns one page of loan history with derived overdue fields populated.
     * The service sets {@code criteria.today} explicitly before querying.
     */
    Page<Loan> getBorrowingHistory(LoanSearchCriteria criteria);

    /**
     * Returns one page of active overdue loans with the day count populated.
     * The service forces {@code overdueOnly} and sets {@code today} explicitly.
     */
    Page<Loan> getOverdueLoans(LoanSearchCriteria criteria);

    /** Returns every active loan with derived overdue fields for the return screen. */
    List<Loan> getActiveLoans();

    /** Returns every active loan as of {@code today}; the no-arg overload uses the current date. */
    List<Loan> getActiveLoans(LocalDate today);

    /** Returns every AVAILABLE copy with its book title for the borrow screen. */
    List<BookCopy> getAvailableCopies();

    /** Returns every ACTIVE member for the borrow and history filters. */
    List<Member> getActiveMembers();

    /**
     * Borrows one available copy for an active member in one transaction.
     *
     * <p>The due date is always {@code loanDate + 14}; no client-supplied due date is
     * accepted.
     *
     * @return the inserted loan with its generated id and computed due date
     * @throws com.library.exception.BusinessRuleException when the copy or member is not
     *                                                      eligible to borrow
     */
    Loan borrowBook(int memberId, int copyId, LocalDate loanDate);

    /**
     * Records the return of an active loan in one transaction and makes its copy AVAILABLE.
     *
     * @throws com.library.exception.BusinessRuleException when the loan was already
     *                                                      returned or its data is inconsistent
     */
    void returnLoan(int loanId, LocalDate returnDate);
}
