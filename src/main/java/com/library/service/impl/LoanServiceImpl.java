package com.library.service.impl;

import com.library.config.ConnectionFactory;
import com.library.config.DatabaseConnectionFactory;
import com.library.dao.BookCopyDAO;
import com.library.dao.LoanDAO;
import com.library.dao.MemberDAO;
import com.library.dao.jdbc.JdbcBookCopyDAO;
import com.library.dao.jdbc.JdbcLoanDAO;
import com.library.dao.jdbc.JdbcMemberDAO;
import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.Page;
import com.library.model.criteria.LoanSearchCriteria;
import com.library.model.enums.CopyStatus;
import com.library.model.enums.LoanStatus;
import com.library.model.enums.MemberStatus;
import com.library.service.LoanService;
import com.library.service.policy.LoanPolicy;
import com.library.util.SqlStateMapper;
import com.library.util.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Loan business logic: borrowing, returning, history, and overdue reports.
 */
public class LoanServiceImpl implements LoanService {

    private final LoanDAO loanDAO;
    private final BookCopyDAO bookCopyDAO;
    private final MemberDAO memberDAO;
    private final ConnectionFactory connectionFactory;

    public LoanServiceImpl() {
        this(new DatabaseConnectionFactory());
    }

    public LoanServiceImpl(ConnectionFactory connectionFactory) {
        this.loanDAO = new JdbcLoanDAO();
        this.bookCopyDAO = new JdbcBookCopyDAO();
        this.memberDAO = new JdbcMemberDAO();
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Page<Loan> getBorrowingHistory(LoanSearchCriteria criteria) {
        LoanSearchCriteria effective = criteria != null ? criteria : new LoanSearchCriteria();
        LocalDate today = LocalDate.now();
        effective.setToday(today);

        try (Connection connection = connectionFactory.open()) {
            return enrichPage(loanDAO.search(connection, effective), today);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to search loans", e);
        }
    }

    @Override
    public Page<Loan> getOverdueLoans(LoanSearchCriteria criteria) {
        LoanSearchCriteria effective = criteria != null ? criteria : new LoanSearchCriteria();
        LocalDate today = LocalDate.now();
        effective.setOverdueOnly(Boolean.TRUE);
        effective.setToday(today);

        try (Connection connection = connectionFactory.open()) {
            return enrichPage(loanDAO.search(connection, effective), today);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to search overdue loans", e);
        }
    }

    @Override
    public List<Loan> getActiveLoans() {
        return getActiveLoans(LocalDate.now());
    }

    @Override
    public List<Loan> getActiveLoans(LocalDate today) {
        LocalDate referenceDate = today != null ? today : LocalDate.now();
        try (Connection connection = connectionFactory.open()) {
            List<Loan> loans = loanDAO.findActive(connection);
            for (Loan loan : loans) {
                LoanPolicy.applyOverdue(loan, referenceDate);
            }
            return loans;
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list active loans", e);
        }
    }

    @Override
    public List<BookCopy> getAvailableCopies() {
        try (Connection connection = connectionFactory.open()) {
            return bookCopyDAO.findAvailableWithBook(connection);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list available copies", e);
        }
    }

    @Override
    public List<Member> getActiveMembers() {
        try (Connection connection = connectionFactory.open()) {
            return memberDAO.findAllActive(connection);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list active members", e);
        }
    }

    @Override
    public Loan borrowBook(int memberId, int copyId, LocalDate loanDate) {
        if (memberId <= 0) {
            throw new ValidationException("memberId", "Select an active member.");
        }
        if (copyId <= 0) {
            throw new ValidationException("copyId", "Select an available copy.");
        }

        LocalDate today = LocalDate.now();
        LocalDate effectiveLoanDate = loanDate != null ? loanDate : today;
        if (effectiveLoanDate.isAfter(today)) {
            throw new ValidationException("loanDate", "Loan date cannot be in the future.");
        }

        Connection connection = null;
        try {
            connection = TransactionManager.begin(connectionFactory);

            BookCopy copy = bookCopyDAO.findByIdForUpdate(connection, copyId).orElse(null);
            if (copy == null) {
                throw new ValidationException("copyId", "The selected copy does not exist.");
            }
            if (copy.getStatus() != CopyStatus.AVAILABLE) {
                throw new BusinessRuleException(
                        "This copy is not available for borrowing (status: " + copy.getStatus() + ").");
            }
            Loan existingActiveLoan = loanDAO.findActiveByCopyId(connection, copyId).orElse(null);
            if (existingActiveLoan != null) {
                throw new BusinessRuleException("This copy already has an active loan.");
            }

            Member member = memberDAO.findById(connection, memberId).orElse(null);
            if (member == null) {
                throw new ValidationException("memberId", "The selected member does not exist.");
            }
            if (member.getStatus() != MemberStatus.ACTIVE) {
                throw new BusinessRuleException("Inactive members cannot borrow books.");
            }

            Loan loan = new Loan();
            loan.setCopyId(copyId);
            loan.setMemberId(memberId);
            loan.setLoanDate(effectiveLoanDate);
            loan.setDueDate(LoanPolicy.dueDate(effectiveLoanDate));
            loan.setReturnDate(null);
            loan.setStatus(LoanStatus.ACTIVE);
            loanDAO.insert(connection, loan);

            int updatedRows = bookCopyDAO.updateStatus(connection, copyId, CopyStatus.BORROWED);
            if (updatedRows != 1) {
                throw new BusinessRuleException(
                        "The copy could not be marked as borrowed. Please try again.");
            }

            TransactionManager.commit(connection);
            return loan;
        } catch (DataAccessException e) {
            TransactionManager.rollback(connection);
            throw translateBorrowFailure(e);
        } catch (SQLException e) {
            TransactionManager.rollback(connection);
            throw new DataAccessException("Could not borrow book", e);
        } catch (RuntimeException e) {
            TransactionManager.rollback(connection);
            throw e;
        } finally {
            TransactionManager.close(connection);
        }
    }

    @Override
    public void returnLoan(int loanId, LocalDate returnDate) {
        if (loanId <= 0) {
            throw new ValidationException("loanId", "Select an active loan.");
        }

        LocalDate today = LocalDate.now();
        LocalDate effectiveReturnDate = returnDate != null ? returnDate : today;
        if (effectiveReturnDate.isAfter(today)) {
            throw new ValidationException("returnDate", "Return date cannot be in the future.");
        }

        Connection connection = null;
        try {
            connection = TransactionManager.begin(connectionFactory);

            Loan loan = loanDAO.findByIdForUpdate(connection, loanId).orElse(null);
            if (loan == null) {
                throw new ValidationException("loanId", "The selected loan does not exist.");
            }
            if (loan.getStatus() != LoanStatus.ACTIVE || loan.getReturnDate() != null) {
                throw new BusinessRuleException("This loan has already been returned.");
            }
            if (!LoanPolicy.isConsistent(loan)) {
                throw new BusinessRuleException(
                        "The loan record is inconsistent and cannot be returned.");
            }
            if (effectiveReturnDate.isBefore(loan.getLoanDate())) {
                throw new ValidationException(
                        "returnDate", "Return date cannot be before the loan date.");
            }

            BookCopy copy = bookCopyDAO.findByIdForUpdate(connection, loan.getCopyId()).orElse(null);
            if (copy == null) {
                throw new BusinessRuleException(
                        "The copy linked to this loan no longer exists.");
            }
            if (copy.getStatus() != CopyStatus.BORROWED) {
                throw new BusinessRuleException(
                        "The copy status is inconsistent with the active loan.");
            }

            int returnedRows = loanDAO.markReturned(connection, loanId, effectiveReturnDate);
            if (returnedRows != 1) {
                throw new BusinessRuleException(
                        "The loan could not be marked as returned. Please try again.");
            }
            int updatedRows = bookCopyDAO.updateStatus(connection, copy.getCopyId(), CopyStatus.AVAILABLE);
            if (updatedRows != 1) {
                throw new BusinessRuleException(
                        "The copy could not be marked as available. Please try again.");
            }

            TransactionManager.commit(connection);
        } catch (DataAccessException e) {
            TransactionManager.rollback(connection);
            throw translateReturnFailure(e);
        } catch (SQLException e) {
            TransactionManager.rollback(connection);
            throw new DataAccessException("Could not return loan", e);
        } catch (RuntimeException e) {
            TransactionManager.rollback(connection);
            throw e;
        } finally {
            TransactionManager.close(connection);
        }
    }

    private static Page<Loan> enrichPage(Page<Loan> page, LocalDate today) {
        List<Loan> content = new ArrayList<>(page.getContent());
        for (Loan loan : content) {
            LoanPolicy.applyOverdue(loan, today);
        }
        return new Page<>(content, page.getTotalElements(), page.getPage(), page.getSize());
    }

    private static RuntimeException translateBorrowFailure(DataAccessException e) {
        if (SqlStateMapper.isUniqueViolation(e)) {
            return new BusinessRuleException("This copy already has an active loan.");
        }
        if (SqlStateMapper.isForeignKeyViolation(e)) {
            return new BusinessRuleException(
                    "The selected member or copy no longer exists.");
        }
        if (SqlStateMapper.isCheckViolation(e)) {
            return new ValidationException("loanDate",
                    "The loan dates do not satisfy the 14-day borrowing period.");
        }
        return e;
    }

    private static RuntimeException translateReturnFailure(DataAccessException e) {
        if (SqlStateMapper.isCheckViolation(e)) {
            return new ValidationException("returnDate",
                    "Return date cannot be before the loan date.");
        }
        if (SqlStateMapper.isForeignKeyViolation(e)) {
            return new BusinessRuleException(
                    "The loan is still referenced by other data and cannot be changed.");
        }
        return e;
    }
}
