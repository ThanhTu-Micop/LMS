package com.library.service.impl;

import com.library.config.AppConfig;
import com.library.config.ConnectionFactory;
import com.library.config.DatabaseConnection;
import com.library.dao.AuthorDAO;
import com.library.dao.BookAuthorDAO;
import com.library.dao.BookCopyDAO;
import com.library.dao.BookDAO;
import com.library.dao.CategoryDAO;
import com.library.dao.LoanDAO;
import com.library.dao.PublisherDAO;
import com.library.dao.jdbc.JdbcAuthorDAO;
import com.library.dao.jdbc.JdbcBookAuthorDAO;
import com.library.dao.jdbc.JdbcBookCopyDAO;
import com.library.dao.jdbc.JdbcBookDAO;
import com.library.dao.jdbc.JdbcCategoryDAO;
import com.library.dao.jdbc.JdbcLoanDAO;
import com.library.dao.jdbc.JdbcPublisherDAO;
import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.NotFoundException;
import com.library.exception.ValidationException;
import com.library.model.Author;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Category;
import com.library.model.Page;
import com.library.model.Publisher;
import com.library.model.criteria.BookSearchCriteria;
import com.library.model.enums.CopyStatus;
import com.library.service.BookService;
import com.library.util.SqlStateMapper;
import com.library.util.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Default {@link BookService} implementation.
 *
 * <p>All write operations run inside one transaction. Validation is performed before the
 * SQL statements so the controller can show field-specific messages; the database
 * constraints remain the final backstop and their SQLState values are translated.
 */
public class BookServiceImpl implements BookService {

    private static final int MAX_ISBN_LENGTH = 20;
    private static final int MIN_ISBN_LENGTH = 13;
    private static final int MAX_TITLE_LENGTH = 255;
    private static final int MIN_PUBLICATION_YEAR = 1000;
    private static final int MAX_PUBLICATION_YEAR = 2100;
    private static final int MAX_INITIAL_COPIES = 100;

    private final BookDAO bookDAO;
    private final BookAuthorDAO bookAuthorDAO;
    private final BookCopyDAO bookCopyDAO;
    private final PublisherDAO publisherDAO;
    private final CategoryDAO categoryDAO;
    private final AuthorDAO authorDAO;
    private final LoanDAO loanDAO;
    private final ConnectionFactory connectionFactory;

    public BookServiceImpl() {
        this(() -> DatabaseConnection.getConnection());
    }

    public BookServiceImpl(ConnectionFactory connectionFactory) {
        this(new JdbcBookDAO(), new JdbcBookAuthorDAO(), new JdbcBookCopyDAO(),
                new JdbcPublisherDAO(), new JdbcCategoryDAO(), new JdbcAuthorDAO(),
                new JdbcLoanDAO(), connectionFactory);
    }

    public BookServiceImpl(BookDAO bookDAO, BookAuthorDAO bookAuthorDAO, BookCopyDAO bookCopyDAO,
                           PublisherDAO publisherDAO, CategoryDAO categoryDAO,
                           AuthorDAO authorDAO, LoanDAO loanDAO) {
        this(bookDAO, bookAuthorDAO, bookCopyDAO, publisherDAO, categoryDAO, authorDAO, loanDAO,
                () -> DatabaseConnection.getConnection());
    }

    public BookServiceImpl(BookDAO bookDAO, BookAuthorDAO bookAuthorDAO, BookCopyDAO bookCopyDAO,
                           PublisherDAO publisherDAO, CategoryDAO categoryDAO,
                           AuthorDAO authorDAO, LoanDAO loanDAO,
                           ConnectionFactory connectionFactory) {
        this.bookDAO = Objects.requireNonNull(bookDAO, "bookDAO must not be null");
        this.bookAuthorDAO = Objects.requireNonNull(bookAuthorDAO, "bookAuthorDAO must not be null");
        this.bookCopyDAO = Objects.requireNonNull(bookCopyDAO, "bookCopyDAO must not be null");
        this.publisherDAO = Objects.requireNonNull(publisherDAO, "publisherDAO must not be null");
        this.categoryDAO = Objects.requireNonNull(categoryDAO, "categoryDAO must not be null");
        this.authorDAO = Objects.requireNonNull(authorDAO, "authorDAO must not be null");
        this.loanDAO = Objects.requireNonNull(loanDAO, "loanDAO must not be null");
        this.connectionFactory = Objects.requireNonNull(connectionFactory,
                "connectionFactory must not be null");
    }

    @Override
    public Page<Book> searchBooks(BookSearchCriteria criteria) {
        BookSearchCriteria effective = criteria != null ? criteria : new BookSearchCriteria();
        try (Connection connection = connectionFactory.open()) {
            return bookDAO.search(connection, effective);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to search books", e);
        }
    }

    @Override
    public Book getBookById(int bookId) {
        try (Connection connection = connectionFactory.open()) {
            Book book = bookDAO.findById(connection, bookId)
                    .orElseThrow(() -> new NotFoundException("Book " + bookId + " was not found."));
            book.setAuthors(bookAuthorDAO.findByBookId(connection, bookId));
            return book;
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to load book " + bookId, e);
        }
    }

    @Override
    public List<BookCopy> getCopies(int bookId) {
        try (Connection connection = connectionFactory.open()) {
            return bookCopyDAO.findByBookId(connection, bookId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to load copies of book " + bookId, e);
        }
    }

    @Override
    public int createBook(Book book, List<Integer> authorIds, int initialCopyCount) {
        Objects.requireNonNull(book, "book must not be null");
        try {
            return TransactionManager.inTransaction(connectionFactory, connection -> {
                validateBook(connection, book, null);
                List<Integer> validatedAuthorIds = validateAuthors(connection, authorIds);
                validateInitialCopyCount(initialCopyCount);

                bookDAO.insert(connection, book);
                bookAuthorDAO.replaceForBook(connection, book.getBookId(), validatedAuthorIds);
                createInitialCopies(connection, book.getBookId(), initialCopyCount);
                return book.getBookId();
            });
        } catch (DataAccessException e) {
            throw translateWriteFailure(e, "book");
        }
    }

    @Override
    public void updateBook(Book book, List<Integer> authorIds) {
        Objects.requireNonNull(book, "book must not be null");
        if (book.getBookId() == null) {
            throw new ValidationException("id", "Select a book to update.");
        }
        try {
            TransactionManager.inTransaction(connectionFactory, connection -> {
                bookDAO.findById(connection, book.getBookId())
                        .orElseThrow(() -> new NotFoundException(
                                "Book " + book.getBookId() + " was not found."));
                validateBook(connection, book, book.getBookId());
                List<Integer> validatedAuthorIds = validateAuthors(connection, authorIds);

                bookDAO.update(connection, book);
                bookAuthorDAO.replaceForBook(connection, book.getBookId(), validatedAuthorIds);
                return null;
            });
        } catch (DataAccessException e) {
            throw translateWriteFailure(e, "book");
        }
    }

    @Override
    public void deleteBook(int bookId) {
        try {
            TransactionManager.inTransaction(connectionFactory, connection -> {
                bookDAO.findById(connection, bookId)
                        .orElseThrow(() -> new NotFoundException("Book " + bookId + " was not found."));
                if (loanDAO.existsByBookId(connection, bookId)) {
                    throw new BusinessRuleException(
                            "This book cannot be deleted because it has loan history.");
                }
                bookAuthorDAO.deleteByBookId(connection, bookId);
                bookCopyDAO.deleteByBookId(connection, bookId);
                bookDAO.delete(connection, bookId);
                return null;
            });
        } catch (DataAccessException e) {
            throw translateWriteFailure(e, "book");
        }
    }

    @Override
    public List<Publisher> listPublishers() {
        try (Connection connection = connectionFactory.open()) {
            return publisherDAO.search(connection, referenceCriteria()).getContent();
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list publishers", e);
        }
    }

    @Override
    public List<Category> listCategories() {
        try (Connection connection = connectionFactory.open()) {
            return categoryDAO.search(connection, referenceCriteria()).getContent();
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list categories", e);
        }
    }

    @Override
    public List<Author> listAuthors() {
        try (Connection connection = connectionFactory.open()) {
            return authorDAO.search(connection, referenceCriteria()).getContent();
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list authors", e);
        }
    }

    private static BookSearchCriteria referenceCriteria() {
        BookSearchCriteria criteria = new BookSearchCriteria();
        criteria.setPage(0);
        criteria.setSize(AppConfig.MAX_PAGE_SIZE);
        return criteria;
    }

    private void validateBook(Connection connection, Book book, Integer excludeBookId) {
        Map<String, String> errors = new LinkedHashMap<>();

        String isbn = trimToNull(book.getIsbn());
        if (isbn == null) {
            errors.put("isbn", "ISBN is required.");
        } else {
            book.setIsbn(isbn);
            if (isbn.length() < MIN_ISBN_LENGTH || isbn.length() > MAX_ISBN_LENGTH) {
                errors.put("isbn", "ISBN must be between 13 and 20 characters.");
            } else if (bookDAO.isbnExists(connection, isbn, excludeBookId)) {
                errors.put("isbn", "A book with this ISBN already exists.");
            }
        }

        String title = trimToNull(book.getTitle());
        if (title == null) {
            errors.put("title", "Title is required.");
        } else {
            book.setTitle(title);
            if (title.length() > MAX_TITLE_LENGTH) {
                errors.put("title", "Title must be at most 255 characters.");
            }
        }

        if (book.getPublisherId() == null) {
            errors.put("publisherId", "Select a publisher.");
        } else if (!publisherDAO.findById(connection, book.getPublisherId()).isPresent()) {
            errors.put("publisherId", "The selected publisher no longer exists.");
        }

        if (book.getCategoryId() == null) {
            errors.put("categoryId", "Select a category.");
        } else if (!categoryDAO.findById(connection, book.getCategoryId()).isPresent()) {
            errors.put("categoryId", "The selected category no longer exists.");
        }

        Integer year = book.getPublicationYear();
        if (year != null && (year < MIN_PUBLICATION_YEAR || year > MAX_PUBLICATION_YEAR)) {
            errors.put("publicationYear", "Publication year must be between 1000 and 2100.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private List<Integer> validateAuthors(Connection connection, List<Integer> authorIds) {
        Map<String, String> errors = new LinkedHashMap<>();
        Set<Integer> uniqueIds = new LinkedHashSet<>();
        if (authorIds != null) {
            for (Integer authorId : authorIds) {
                if (authorId != null) {
                    uniqueIds.add(authorId);
                }
            }
        }
        if (uniqueIds.isEmpty()) {
            errors.put("authorIds", "Select at least one author.");
        } else {
            for (Integer authorId : uniqueIds) {
                if (!authorDAO.findById(connection, authorId).isPresent()) {
                    errors.put("authorIds", "One or more selected authors no longer exist.");
                    break;
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return new ArrayList<>(uniqueIds);
    }

    private void validateInitialCopyCount(int initialCopyCount) {
        if (initialCopyCount < 0) {
            throw new ValidationException("initialCopyCount", "Initial copies cannot be negative.");
        }
        if (initialCopyCount > MAX_INITIAL_COPIES) {
            throw new ValidationException("initialCopyCount",
                    "Initial copies cannot exceed " + MAX_INITIAL_COPIES + ".");
        }
    }

    private void createInitialCopies(Connection connection, int bookId, int count) {
        for (int index = 1; index <= count; index++) {
            BookCopy copy = new BookCopy();
            copy.setBookId(bookId);
            copy.setCopyCode("B" + bookId + "-C" + index);
            copy.setStatus(CopyStatus.AVAILABLE);
            bookCopyDAO.insert(connection, copy);
        }
    }

    private RuntimeException translateWriteFailure(DataAccessException e, String entityLabel) {
        if (SqlStateMapper.isUniqueViolation(e)) {
            return new ValidationException("isbn", "A book with this ISBN already exists.");
        }
        if (SqlStateMapper.isForeignKeyViolation(e)) {
            return new BusinessRuleException(
                    "The " + entityLabel + " is still referenced by other data and cannot be changed.");
        }
        if (SqlStateMapper.isCheckViolation(e)) {
            return new ValidationException("The submitted book values violate the stored data rules.");
        }
        return e;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
