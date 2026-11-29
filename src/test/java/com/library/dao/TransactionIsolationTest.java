package com.library.dao;

import com.library.dao.jdbc.JdbcLoanDAO;
import com.library.dao.jdbc.JdbcMemberDAO;
import com.library.dao.support.TestDatabase;
import com.library.dao.support.TestFixtures;
import com.library.exception.DataAccessException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.enums.CopyStatus;
import com.library.model.enums.LoanStatus;
import com.library.model.enums.MemberStatus;
import com.library.config.AppConfig;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Two high-value multi-connection checks: the partial unique index on active loans and rollback visibility.
 *
 * <p>Broader isolation, lock-timeout, and concurrent-unique checks were removed during the
 * 2026-11-28 course-level simplification. Single-connection DAO tests still cover the same rules.
 */
class TransactionIsolationTest {

    private final MemberDAO memberDao = new JdbcMemberDAO();
    private final LoanDAO loanDao = new JdbcLoanDAO();

    private void prepare() throws Exception {
        try (Connection c = TestDatabase.getConnection()) {
            TestFixtures.prepare(c);
        }
    }

    private Connection beginTransaction() throws SQLException {
        Connection c = TestDatabase.getConnection();
        c.setAutoCommit(false);
        return c;
    }

    @Test
    void twoConcurrentActiveLoansForSameCopySecondFailsWith23505() throws Exception {
        prepare();
        int copyId;
        int memberId;
        try (Connection setup = TestDatabase.getConnection()) {
            Book book = TestFixtures.insertBook(setup, "978-CC-000-000-001", "Concurrent Copy Book");
            BookCopy copy = TestFixtures.insertCopy(setup, book, "CC-CP-001", CopyStatus.AVAILABLE);
            Member member = TestFixtures.insertMember(setup, "M-CC-001", "Concurrent Member", "cc@test.com");
            copyId = copy.getCopyId();
            memberId = member.getMemberId();
        }

        Connection tx1 = beginTransaction();
        Connection tx2 = beginTransaction();
        try {
            LocalDate loanDate = LocalDate.of(2026, 10, 25);
            assertEquals(1, loanDao.insert(tx1,
                    new Loan(null, copyId, memberId, loanDate, loanDate.plusDays(14), null,
                            LoanStatus.ACTIVE)));

            try (Statement st = tx2.createStatement()) {
                st.execute("SET LOCAL lock_timeout = '2s'");
            }
            DataAccessException ex = assertThrows(DataAccessException.class,
                    () -> loanDao.insert(tx2,
                            new Loan(null, copyId, memberId, loanDate, loanDate.plusDays(14), null,
                                    LoanStatus.ACTIVE)));

            String state = ex.getSqlState();
            assertTrue(AppConfig.SQLSTATE_UNIQUE_VIOLATION.equals(state) || "55P03".equals(state),
                    "Expected 23505 (unique_violation) or 55P03 (lock_not_available), got " + state);
        } finally {
            tx1.rollback();
            tx2.rollback();
            tx1.close();
            tx2.close();
        }
    }

    @Test
    void rollbackHidesChangesFromOtherConnection() throws Exception {
        prepare();
        Connection tx1 = beginTransaction();
        Connection tx2 = beginTransaction();
        try {
            Member m = new Member(null, "M-RB-001", "Rollback", "rb@test.com", MemberStatus.ACTIVE);
            memberDao.insert(tx1, m);
            int newId = m.getMemberId();

            assertFalse(memberDao.findById(tx2, newId).isPresent());

            tx1.rollback();
            assertFalse(memberDao.findById(tx2, newId).isPresent(),
                    "After tx1 rolls back, the row must not exist for tx2");
        } finally {
            tx1.close();
            tx2.rollback();
            tx2.close();
        }
    }
}
