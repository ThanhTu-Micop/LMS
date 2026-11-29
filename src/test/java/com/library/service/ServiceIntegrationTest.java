package com.library.service;

import com.library.config.ConnectionFactory;
import com.library.dao.jdbc.JdbcBookAuthorDAO;
import com.library.dao.jdbc.JdbcBookCopyDAO;
import com.library.dao.jdbc.JdbcBookDAO;
import com.library.dao.jdbc.JdbcLoanDAO;
import com.library.dao.jdbc.JdbcMemberDAO;
import com.library.dao.support.TestDatabase;
import com.library.dao.support.TestFixtures;
import com.library.exception.BusinessRuleException;
import com.library.model.Author;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.Page;
import com.library.model.criteria.LoanSearchCriteria;
import com.library.model.enums.CopyStatus;
import com.library.model.enums.LoanStatus;
import com.library.model.enums.MemberStatus;
import com.library.service.impl.BookServiceImpl;
import com.library.service.impl.LoanServiceImpl;
import com.library.service.impl.MemberServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for the Controller/Service acceptance rules on {@code library_test}.
 *
 * <p>Every test uses the real JDBC DAOs and real transactions, but injects a
 * {@link ConnectionFactory} that points at the test database. Production services keep using
 * {@code DatabaseConnection} and are never pointed at a development database by the suite.
 */
class ServiceIntegrationTest {

    private final JdbcBookDAO bookDAO = new JdbcBookDAO();
    private final JdbcBookCopyDAO copyDAO = new JdbcBookCopyDAO();
    private final JdbcLoanDAO loanDAO = new JdbcLoanDAO();
    private final JdbcBookAuthorDAO bookAuthorDAO = new JdbcBookAuthorDAO();

    private BookService bookService;
    private MemberService memberService;
    private LoanService loanService;

    @BeforeEach
    void setUp() throws Exception {
        try (Connection connection = TestDatabase.getConnection()) {
            TestFixtures.prepare(connection);
        }
        ConnectionFactory testConnections = () -> TestDatabase.getConnection();
        bookService = new BookServiceImpl(testConnections);
        memberService = new MemberServiceImpl(testConnections);
        loanService = new LoanServiceImpl(testConnections);
    }

    @Test
    void borrowMarksLoanActiveAndCopyBorrowed() throws Exception {
        Book book;
        BookCopy copy;
        Member member;
        try (Connection connection = TestDatabase.getConnection()) {
            book = TestFixtures.insertBook(connection, "978-SVC-BORROW-01", "Borrow Service");
            copy = TestFixtures.insertCopy(connection, book, "SVC-BORROW-CP-1", CopyStatus.AVAILABLE);
            member = TestFixtures.insertMember(connection, "M-SVC-BORROW-1", "Borrower", "borrow@test.com");
        }

        LocalDate loanDate = LocalDate.now().minusDays(2);
        Loan loan = loanService.borrowBook(member.getMemberId(), copy.getCopyId(), loanDate);

        assertNotNull(loan.getLoanId());
        assertEquals(LoanStatus.ACTIVE, loan.getStatus());
        assertEquals(loanDate, loan.getLoanDate());
        assertEquals(loanDate.plusDays(14), loan.getDueDate());
        assertNotNull(loan.getDueDate());
        assertTrue(loan.getReturnDate() == null);

        try (Connection connection = TestDatabase.getConnection()) {
            BookCopy storedCopy = copyDAO.findByIdForUpdate(connection, copy.getCopyId()).orElseThrow();
            assertEquals(CopyStatus.BORROWED, storedCopy.getStatus());

            Loan storedLoan = loanDAO.findActiveByCopyId(connection, copy.getCopyId()).orElseThrow();
            assertEquals(loan.getLoanId(), storedLoan.getLoanId());
            assertEquals(member.getMemberId(), storedLoan.getMemberId());
            assertEquals(LoanStatus.ACTIVE, storedLoan.getStatus());
        }
    }

    @Test
    void returnMarksLoanReturnedAndCopyAvailable() throws Exception {
        Book book;
        BookCopy copy;
        Loan loan;
        try (Connection connection = TestDatabase.getConnection()) {
            book = TestFixtures.insertBook(connection, "978-SVC-RETURN-01", "Return Service");
            copy = TestFixtures.insertCopy(connection, book, "SVC-RETURN-CP-1", CopyStatus.BORROWED);
            Member member = TestFixtures.insertMember(connection, "M-SVC-RETURN-1", "Returner", "return@test.com");
            loan = TestFixtures.insertActiveLoan(connection, copy, member, LocalDate.now().minusDays(4));
        }

        LocalDate returnDate = LocalDate.now();
        loanService.returnLoan(loan.getLoanId(), returnDate);

        try (Connection connection = TestDatabase.getConnection()) {
            assertEquals(CopyStatus.AVAILABLE,
                    copyDAO.findByIdForUpdate(connection, copy.getCopyId()).orElseThrow().getStatus());
            assertFalse(loanDAO.findActiveByCopyId(connection, copy.getCopyId()).isPresent());

            LoanSearchCriteria criteria = new LoanSearchCriteria();
            criteria.setCopyId(copy.getCopyId());
            Loan storedLoan = loanDAO.search(connection, criteria).getContent().get(0);
            assertEquals(LoanStatus.RETURNED, storedLoan.getStatus());
            assertEquals(returnDate, storedLoan.getReturnDate());
        }
    }

    @Test
    void overdueQueriesPopulateDerivedFields() throws Exception {
        Book book;
        BookCopy copy;
        Loan loan;
        LocalDate today = LocalDate.now();
        LocalDate loanDate = today.minusDays(20);
        try (Connection connection = TestDatabase.getConnection()) {
            book = TestFixtures.insertBook(connection, "978-SVC-OVERDUE-1", "Overdue Service");
            copy = TestFixtures.insertCopy(connection, book, "SVC-OVERDUE-CP-1", CopyStatus.BORROWED);
            Member member = TestFixtures.insertMember(connection, "M-SVC-OVERDUE-1", "Overdue", "overdue@test.com");
            loan = TestFixtures.insertActiveLoan(connection, copy, member, loanDate);
        }

        Page<Loan> overdue = loanService.getOverdueLoans(new LoanSearchCriteria());
        assertEquals(1, overdue.getTotalElements());
        Loan overdueLoan = overdue.getContent().get(0);
        assertEquals(loan.getLoanId(), overdueLoan.getLoanId());
        assertTrue(overdueLoan.isOverdue());
        assertEquals(6L, overdueLoan.getDaysOverdue());

        LoanSearchCriteria criteria = new LoanSearchCriteria();
        criteria.setBookId(book.getBookId());
        Page<Loan> history = loanService.getBorrowingHistory(criteria);
        Loan historyLoan = history.getContent().get(0);
        assertTrue(historyLoan.isOverdue());
        assertEquals(6L, historyLoan.getDaysOverdue());

        List<Loan> active = loanService.getActiveLoans(today);
        assertEquals(1, active.size());
        assertTrue(active.get(0).isOverdue());
        assertEquals(6L, active.get(0).getDaysOverdue());
    }

    @Test
    void bookDetailIncludesLinkedAuthors() throws Exception {
        int bookId;
        try (Connection connection = TestDatabase.getConnection()) {
            Book book = TestFixtures.insertBook(connection, "978-SVC-AUTHORS-1", "Authors Service");
            bookId = book.getBookId();
            bookAuthorDAO.replaceForBook(connection, bookId, List.of(1, 2));
        }

        Book detail = bookService.getBookById(bookId);

        assertEquals(2, detail.getAuthors().size());
        List<String> names = detail.getAuthors().stream().map(Author::getName).toList();
        assertTrue(names.contains("Nguyen Nhat Anh"));
        assertTrue(names.contains("Nam Cao"));
    }

    @Test
    void createBookCreatesAuthorsAndInitialCopiesInOneTransaction() throws Exception {
        Book book = TestFixtures.newBook("978-SVC-CREATE-01", "Created Service");
        int bookId = bookService.createBook(book, List.of(3), 2);

        assertTrue(bookId > 0);
        Book detail = bookService.getBookById(bookId);
        assertEquals(1, detail.getAuthors().size());
        assertEquals(3, detail.getAuthors().get(0).getAuthorId());
        assertEquals(2, bookService.getCopies(bookId).size());
        assertEquals(2, detail.getAvailableCopies());
    }

    @Test
    void deactivationIsRejectedWhileActiveLoansExist() throws Exception {
        BookCopy copy;
        Member member;
        try (Connection connection = TestDatabase.getConnection()) {
            Book book = TestFixtures.insertBook(connection, "978-SVC-MEMBER-01", "Member Service");
            copy = TestFixtures.insertCopy(connection, book, "SVC-MEMBER-CP-1", CopyStatus.BORROWED);
            member = TestFixtures.insertMember(connection, "M-SVC-MEMBER-1", "Member", "member@test.com");
            TestFixtures.insertActiveLoan(connection, copy, member, LocalDate.now().minusDays(1));
        }

        Member update = new Member(member.getMemberId(), member.getMemberCode(),
                member.getFullName(), member.getEmail(), MemberStatus.INACTIVE);

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> memberService.updateMember(update));
        assertTrue(error.getMessage().contains("active loans"));

        assertEquals(MemberStatus.ACTIVE,
                memberService.getMemberById(member.getMemberId()).getStatus());
    }

    @Test
    void failedBorrowRollsBackTheWholeTransaction() throws Exception {
        BookCopy copy;
        Member inactiveMember;
        try (Connection connection = TestDatabase.getConnection()) {
            Book book = TestFixtures.insertBook(connection, "978-SVC-ROLLBACK-1", "Rollback Service");
            copy = TestFixtures.insertCopy(connection, book, "SVC-ROLLBACK-CP-1", CopyStatus.AVAILABLE);
            inactiveMember = TestFixtures.insertMember(connection, "M-SVC-ROLLBACK-1",
                    "Inactive", "inactive@test.com", MemberStatus.INACTIVE);
        }

        assertThrows(BusinessRuleException.class,
                () -> loanService.borrowBook(inactiveMember.getMemberId(), copy.getCopyId(), LocalDate.now()));

        try (Connection connection = TestDatabase.getConnection()) {
            assertFalse(loanDAO.findActiveByCopyId(connection, copy.getCopyId()).isPresent());
            assertEquals(CopyStatus.AVAILABLE,
                    copyDAO.findByIdForUpdate(connection, copy.getCopyId()).orElseThrow().getStatus());
        }
    }

    @Test
    void bookWithLoanHistoryCannotBeDeleted() throws Exception {
        int bookId;
        try (Connection connection = TestDatabase.getConnection()) {
            Book book = TestFixtures.insertBook(connection, "978-SVC-DELETE-001", "Delete Service");
            bookId = book.getBookId();
            BookCopy copy = TestFixtures.insertCopy(connection, book, "SVC-DELETE-CP-1", CopyStatus.BORROWED);
            Member member = TestFixtures.insertMember(connection, "M-SVC-DELETE-1", "Delete", "delete@test.com");
            TestFixtures.insertActiveLoan(connection, copy, member, LocalDate.now().minusDays(1));
        }

        assertThrows(BusinessRuleException.class, () -> bookService.deleteBook(bookId));
        assertNotNull(bookService.getBookById(bookId));
    }
}
