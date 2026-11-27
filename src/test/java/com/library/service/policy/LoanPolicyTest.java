package com.library.service.policy;

import com.library.model.Loan;
import com.library.model.enums.LoanStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the derived overdue rules. These do not touch the database.
 */
class LoanPolicyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 13);

    @Test
    void dueDateIsExactlyFourteenCalendarDaysAfterLoanDate() {
        LocalDate loanDate = LocalDate.of(2026, 11, 1);

        assertEquals(LocalDate.of(2026, 11, 15), LoanPolicy.dueDate(loanDate));
    }

    @Test
    void activeLoanPastDueDateIsOverdueWithDayCount() {
        Loan loan = activeLoan(LocalDate.of(2026, 11, 1));

        LoanPolicy.applyOverdue(loan, TODAY);

        assertTrue(loan.isOverdue());
        assertEquals(12L, loan.getDaysOverdue());
    }

    @Test
    void activeLoanDueTodayIsNotOverdue() {
        Loan loan = activeLoan(TODAY);

        LoanPolicy.applyOverdue(loan, TODAY);

        assertFalse(loan.isOverdue());
        assertEquals(0L, loan.getDaysOverdue());
    }

    @Test
    void returnedLoanIsNeverOverdue() {
        Loan loan = activeLoan(LocalDate.of(2026, 10, 1));
        loan.setStatus(LoanStatus.RETURNED);
        loan.setReturnDate(LocalDate.of(2026, 10, 5));

        LoanPolicy.applyOverdue(loan, TODAY);

        assertFalse(loan.isOverdue());
        assertEquals(0L, loan.getDaysOverdue());
    }

    private static Loan activeLoan(LocalDate dueDate) {
        Loan loan = new Loan();
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setLoanDate(dueDate.minusDays(14));
        loan.setDueDate(dueDate);
        return loan;
    }
}
