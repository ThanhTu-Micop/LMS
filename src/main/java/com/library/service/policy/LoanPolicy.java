package com.library.service.policy;

import com.library.config.AppConfig;
import com.library.model.Loan;
import com.library.model.enums.LoanStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Business rules shared by borrowing, returning, history, and overdue screens.
 *
 * <p>The loan period is exactly 14 calendar days. Overdue is derived from the dates and is
 * never stored as a loan status.
 */
public final class LoanPolicy {

    private LoanPolicy() {
    }

    /** Returns the due date for a loan, exactly 14 calendar days after the loan date. */
    public static LocalDate dueDate(LocalDate loanDate) {
        if (loanDate == null) {
            throw new IllegalArgumentException("loanDate must not be null");
        }
        return loanDate.plusDays(AppConfig.LOAN_PERIOD_DAYS);
    }

    /** Returns true when the loan has no return date and its due date is before today. */
    public static boolean isOverdue(Loan loan, LocalDate today) {
        return loan != null
                && loan.getReturnDate() == null
                && loan.getDueDate() != null
                && loan.getDueDate().isBefore(today);
    }

    /** Returns the number of whole days past due, or zero when the loan is not overdue. */
    public static long daysOverdue(Loan loan, LocalDate today) {
        if (!isOverdue(loan, today)) {
            return 0L;
        }
        return ChronoUnit.DAYS.between(loan.getDueDate(), today);
    }

    /**
     * Computes and stores the derived display fields on a loan. The returned value is the
     * same loan instance for convenient stream-free loops.
     */
    public static Loan applyOverdue(Loan loan, LocalDate today) {
        if (loan != null) {
            loan.setOverdue(isOverdue(loan, today));
            loan.setDaysOverdue(daysOverdue(loan, today));
        }
        return loan;
    }

    /**
     * A loan is consistent when an ACTIVE loan has no return date and a RETURNED loan has
     * one. Newly created loans use {@link LoanStatus#ACTIVE}.
     */
    public static boolean isConsistent(Loan loan) {
        if (loan == null || loan.getStatus() == null) {
            return false;
        }
        if (loan.getStatus() == LoanStatus.ACTIVE) {
            return loan.getReturnDate() == null;
        }
        return loan.getReturnDate() != null;
    }
}
