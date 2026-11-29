package com.library.dao.jdbc;

import com.library.dao.LoanDAO;
import com.library.exception.DataAccessException;
import com.library.model.Loan;
import com.library.model.Page;
import com.library.model.criteria.LoanSearchCriteria;
import com.library.model.enums.LoanStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link LoanDAO}.
 *
 * <p>Handwritten SQL through JDBC; no ORM. History and active-loan list reads join
 * {@code book_copies}, {@code books}, and {@code members} to populate display fields.
 * Locking queries stay on the base {@code loans} table so PostgreSQL does not reject
 * {@code FOR UPDATE} on the nullable side of an outer join. The DAO never commits, rolls
 * back, or closes the caller's connection.
 */
public class JdbcLoanDAO implements LoanDAO {

    private static final String STATUS_RETURNED = LoanStatus.RETURNED.name();
    private static final String STATUS_ACTIVE = LoanStatus.ACTIVE.name();

    private static final String INSERT =
            "INSERT INTO loans (copy_id, member_id, loan_date, due_date, return_date, status) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String BASE_COLUMNS =
            "l.loan_id, l.copy_id, l.member_id, l.loan_date, l.due_date, " +
            "l.return_date, l.status, l.created_at";

    private static final String DISPLAY_COLUMNS =
            BASE_COLUMNS + ", b.title AS book_title, bc.copy_code, m.full_name AS member_name";

    private static final String DISPLAY_JOINS =
            " FROM loans l " +
            "JOIN book_copies bc ON bc.copy_id = l.copy_id " +
            "JOIN books b ON b.book_id = bc.book_id " +
            "JOIN members m ON m.member_id = l.member_id ";

    private static final String FIND_BY_ID_FOR_UPDATE =
            "SELECT " + BASE_COLUMNS + " FROM loans l WHERE l.loan_id = ? FOR UPDATE";

    private static final String FIND_ACTIVE_BY_COPY_ID =
            "SELECT " + BASE_COLUMNS + " FROM loans l " +
            "WHERE l.copy_id = ? AND l.return_date IS NULL FOR UPDATE";

    private static final String MARK_RETURNED =
            "UPDATE loans SET return_date = ?, status = '" + STATUS_RETURNED + "' WHERE loan_id = ? AND return_date IS NULL";

    private static final String COUNT_SEARCH_BASE =
            "SELECT COUNT(*) FROM loans l WHERE 1 = 1";

    private static final String SEARCH_BASE =
            "SELECT " + DISPLAY_COLUMNS + DISPLAY_JOINS + "WHERE 1 = 1";

    private static final String FIND_ACTIVE =
            "SELECT " + DISPLAY_COLUMNS + DISPLAY_JOINS +
            "WHERE l.return_date IS NULL ORDER BY l.loan_id";

    private static final String EXISTS_BY_BOOK_ID =
            "SELECT COUNT(*) FROM loans l " +
            "JOIN book_copies bc ON bc.copy_id = l.copy_id " +
            "WHERE bc.book_id = ?";

    private static final String COUNT_ACTIVE =
            "SELECT COUNT(*) FROM loans WHERE return_date IS NULL";

    private static final String COUNT_OVERDUE =
            "SELECT COUNT(*) FROM loans WHERE return_date IS NULL AND due_date < ?";

    @Override
    public int insert(Connection c, Loan loan) {
        String message = "Failed to insert loan for copyId=" + loan.getCopyId();
        try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, loan.getCopyId());
            ps.setInt(2, loan.getMemberId());
            ps.setObject(3, loan.getLoanDate());
            ps.setObject(4, loan.getDueDate());
            ps.setObject(5, loan.getReturnDate());
            ps.setString(6, statusName(loan.getStatus()));
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException(message + ": no rows affected");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException(message + ": no generated key");
                }
                loan.setLoanId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        return 1;
    }

    @Override
    public Optional<Loan> findByIdForUpdate(Connection c, int loanId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID_FOR_UPDATE)) {
            ps.setInt(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapLoan(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to lock loan id: " + loanId, e);
        }
    }

    @Override
    public Optional<Loan> findActiveByCopyId(Connection c, int copyId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_ACTIVE_BY_COPY_ID)) {
            ps.setInt(1, copyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapLoan(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find active loan by copy id: " + copyId, e);
        }
    }

    @Override
    public int markReturned(Connection c, int loanId, LocalDate returnDate) {
        try (PreparedStatement ps = c.prepareStatement(MARK_RETURNED)) {
            ps.setObject(1, returnDate);
            ps.setInt(2, loanId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to mark loan returned id=" + loanId, e);
        }
    }

    @Override
    public Page<Loan> search(Connection c, LoanSearchCriteria criteria) {
        StringBuilder countSql = new StringBuilder(COUNT_SEARCH_BASE);
        StringBuilder dataSql = new StringBuilder(SEARCH_BASE);
        List<Object> filterParams = new ArrayList<>();

        appendFilters(countSql, dataSql, criteria, filterParams);

        long total = 0;
        try (PreparedStatement ps = c.prepareStatement(countSql.toString())) {
            bindAll(ps, filterParams);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    total = rs.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to search loans", e);
        }

        List<Loan> loans = new ArrayList<>();
        if (total > 0) {
            dataSql.append(" ORDER BY l.loan_date DESC, l.loan_id LIMIT ? OFFSET ?");
            List<Object> dataParams = new ArrayList<>(filterParams);
            dataParams.add(criteria.getSize());
            dataParams.add((long) criteria.getPage() * criteria.getSize());
            try (PreparedStatement ps = c.prepareStatement(dataSql.toString())) {
                bindAll(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        loans.add(mapLoanWithDisplay(rs));
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to search loans", e);
            }
        }
        return new Page<>(loans, total, criteria.getPage(), criteria.getSize());
    }

    @Override
    public List<Loan> findActive(Connection c) {
        List<Loan> loans = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(FIND_ACTIVE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                loans.add(mapLoanWithDisplay(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find active loans", e);
        }
        return loans;
    }

    @Override
    public boolean existsByBookId(Connection c, int bookId) {
        try (PreparedStatement ps = c.prepareStatement(EXISTS_BY_BOOK_ID)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check loan history by book id: " + bookId, e);
        }
    }

    @Override
    public long countActive(Connection c) {
        return count(c, COUNT_ACTIVE, "Failed to count active loans");
    }

    @Override
    public long countOverdue(Connection c, LocalDate today) {
        try (PreparedStatement ps = c.prepareStatement(COUNT_OVERDUE)) {
            ps.setObject(1, today);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to count overdue loans as of " + today, e);
        }
    }

    private void appendFilters(StringBuilder countSql, StringBuilder dataSql,
                               LoanSearchCriteria criteria, List<Object> params) {
        if (criteria.getMemberId() != null) {
            String clause = " AND l.member_id = ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getMemberId());
        }
        if (criteria.getCopyId() != null) {
            String clause = " AND l.copy_id = ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getCopyId());
        }
        if (criteria.getBookId() != null) {
            String clause = " AND EXISTS (SELECT 1 FROM book_copies bc " +
                    "WHERE bc.copy_id = l.copy_id AND bc.book_id = ?)";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getBookId());
        }
        if (criteria.getStatus() != null) {
            String clause = " AND l.status = ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getStatus().name());
        }
        if (criteria.getFromDate() != null) {
            String clause = " AND l.loan_date >= ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getFromDate());
        }
        if (criteria.getToDate() != null) {
            String clause = " AND l.loan_date <= ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getToDate());
        }
        if (Boolean.TRUE.equals(criteria.getOverdueOnly())) {
            LocalDate today = criteria.getToday();
            if (today == null) {
                throw new IllegalStateException(
                        "LoanSearchCriteria.today must be set when overdueOnly is true");
            }
            String clause = " AND l.return_date IS NULL AND l.due_date < ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(today);
        }
    }

    private long count(Connection c, String sql, String errorMessage) {
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new DataAccessException(errorMessage, e);
        }
    }

    private static void bindAll(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private static String statusName(LoanStatus status) {
        return status != null ? status.name() : LoanStatus.ACTIVE.name();
    }

    private static Loan mapLoan(ResultSet rs) throws SQLException {
        Loan loan = new Loan();
        loan.setLoanId(rs.getInt("loan_id"));
        loan.setCopyId(rs.getInt("copy_id"));
        loan.setMemberId(rs.getInt("member_id"));
        loan.setLoanDate(rs.getObject("loan_date", LocalDate.class));
        loan.setDueDate(rs.getObject("due_date", LocalDate.class));
        loan.setReturnDate(rs.getObject("return_date", LocalDate.class));
        String status = rs.getString("status");
        loan.setStatus(status != null ? LoanStatus.valueOf(status) : null);
        loan.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return loan;
    }

    private static Loan mapLoanWithDisplay(ResultSet rs) throws SQLException {
        Loan loan = mapLoan(rs);
        loan.setBookTitle(rs.getString("book_title"));
        loan.setCopyCode(rs.getString("copy_code"));
        loan.setMemberName(rs.getString("member_name"));
        return loan;
    }
}
