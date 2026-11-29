package com.library.dao.jdbc;

import com.library.dao.BookDAO;
import com.library.exception.DataAccessException;
import com.library.model.Book;
import com.library.model.Page;
import com.library.model.criteria.BookSearchCriteria;
import com.library.model.enums.CopyStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link BookDAO}.
 *
 * <p>Handwritten SQL through JDBC; no ORM. Reads use enriched joins and an available-copy
 * subquery so list/detail views can render display fields directly. The DAO never commits,
 * rolls back, or closes the caller's connection.
 */
public class JdbcBookDAO implements BookDAO {

    private static final String STATUS_AVAILABLE = CopyStatus.AVAILABLE.name();

    private static final String SELECT_COLUMNS =
            "SELECT b.book_id, b.isbn, b.title, b.publisher_id, b.category_id, " +
            "b.publication_year, b.created_at, " +
            "p.name AS publisher_name, c.name AS category_name, " +
            "(SELECT COUNT(*) FROM book_copies bc " +
            " WHERE bc.book_id = b.book_id AND bc.status = '" + STATUS_AVAILABLE + "') AS available_copies " +
            "FROM books b " +
            "JOIN publishers p ON p.publisher_id = b.publisher_id " +
            "JOIN categories c ON c.category_id = b.category_id ";

    private static final String FIND_BY_ID = SELECT_COLUMNS + "WHERE b.book_id = ?";

    private static final String COUNT_SEARCH_BASE =
            "SELECT COUNT(*) FROM books b WHERE 1 = 1";

    private static final String SEARCH_BASE = SELECT_COLUMNS + "WHERE 1 = 1";

    private static final String INSERT =
            "INSERT INTO books (isbn, title, publisher_id, category_id, publication_year) " +
            "VALUES (?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE books SET isbn = ?, title = ?, publisher_id = ?, category_id = ?, publication_year = ? " +
            "WHERE book_id = ?";

    private static final String DELETE = "DELETE FROM books WHERE book_id = ?";

    private static final String ISBN_EXISTS =
            "SELECT COUNT(*) FROM books WHERE isbn = ? AND book_id <> ?";

    @Override
    public Optional<Book> findById(Connection c, int bookId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapBook(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find book by id: " + bookId, e);
        }
    }

    @Override
    public Page<Book> search(Connection c, BookSearchCriteria criteria) {
        StringBuilder countSql = new StringBuilder(COUNT_SEARCH_BASE);
        StringBuilder dataSql = new StringBuilder(SEARCH_BASE);
        List<Object> filterParams = new ArrayList<>();

        appendSearchFilters(countSql, dataSql, criteria, filterParams);

        long total = 0;
        try (PreparedStatement ps = c.prepareStatement(countSql.toString())) {
            bindAll(ps, filterParams);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    total = rs.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to search books", e);
        }

        List<Book> books = new ArrayList<>();
        if (total > 0) {
            dataSql.append(" ORDER BY b.book_id LIMIT ? OFFSET ?");
            List<Object> dataParams = new ArrayList<>(filterParams);
            dataParams.add(criteria.getSize());
            dataParams.add((long) criteria.getPage() * criteria.getSize());
            try (PreparedStatement ps = c.prepareStatement(dataSql.toString())) {
                bindAll(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        books.add(mapBook(rs));
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to search books", e);
            }
        }
        return new Page<>(books, total, criteria.getPage(), criteria.getSize());
    }

    @Override
    public int insert(Connection c, Book book) {
        String isbn = trimIsbn(book.getIsbn());
        String message = "Failed to insert book: " + isbn;
        try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, isbn);
            ps.setString(2, book.getTitle());
            ps.setInt(3, book.getPublisherId());
            ps.setInt(4, book.getCategoryId());
            ps.setObject(5, book.getPublicationYear());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException(message + ": no rows affected");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException(message + ": no generated key");
                }
                book.setBookId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        return 1;
    }

    @Override
    public void update(Connection c, Book book) {
        String message = "Failed to update book id=" + book.getBookId();
        int affected;
        try (PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, trimIsbn(book.getIsbn()));
            ps.setString(2, book.getTitle());
            ps.setInt(3, book.getPublisherId());
            ps.setInt(4, book.getCategoryId());
            ps.setObject(5, book.getPublicationYear());
            ps.setInt(6, book.getBookId());
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public void delete(Connection c, int bookId) {
        String message = "Failed to delete book id=" + bookId;
        int affected;
        try (PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, bookId);
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public boolean isbnExists(Connection c, String isbn, Integer excludeBookId) {
        String value = trimIsbn(isbn);
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        int excluded = excludeBookId != null ? excludeBookId : -1;
        try (PreparedStatement ps = c.prepareStatement(ISBN_EXISTS)) {
            ps.setString(1, value);
            ps.setInt(2, excluded);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check ISBN exists: " + value, e);
        }
    }

    private void appendSearchFilters(StringBuilder countSql, StringBuilder dataSql,
                                     BookSearchCriteria criteria, List<Object> params) {
        if (criteria.getKeyword() != null && !criteria.getKeyword().trim().isEmpty()) {
            String clause = " AND (LOWER(b.title) LIKE LOWER(?) OR LOWER(b.isbn) LIKE LOWER(?))";
            countSql.append(clause);
            dataSql.append(clause);
            String like = likePattern(criteria.getKeyword());
            params.add(like);
            params.add(like);
        }
        if (criteria.getPublisherId() != null) {
            String clause = " AND b.publisher_id = ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getPublisherId());
        }
        if (criteria.getCategoryId() != null) {
            String clause = " AND b.category_id = ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getCategoryId());
        }
        if (criteria.getAuthorName() != null && !criteria.getAuthorName().trim().isEmpty()) {
            String clause = " AND EXISTS (SELECT 1 FROM book_authors ba " +
                    "JOIN authors a ON a.author_id = ba.author_id " +
                    "WHERE ba.book_id = b.book_id AND LOWER(a.name) LIKE LOWER(?))";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(likePattern(criteria.getAuthorName()));
        }
        if (Boolean.TRUE.equals(criteria.getAvailableOnly())) {
            String clause = " AND EXISTS (SELECT 1 FROM book_copies bc " +
                    "WHERE bc.book_id = b.book_id AND bc.status = '" + STATUS_AVAILABLE + "')";
            countSql.append(clause);
            dataSql.append(clause);
        }
    }

    private static void bindAll(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private static String likePattern(String value) {
        if (value == null) {
            return null;
        }
        String escaped = value.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static String trimIsbn(String isbn) {
        return isbn != null ? isbn.trim() : null;
    }

    private static Book mapBook(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setBookId(rs.getInt("book_id"));
        book.setIsbn(rs.getString("isbn"));
        book.setTitle(rs.getString("title"));
        book.setPublisherId(rs.getInt("publisher_id"));
        book.setCategoryId(rs.getInt("category_id"));
        int year = rs.getInt("publication_year");
        book.setPublicationYear(rs.wasNull() ? null : year);
        book.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        book.setPublisherName(rs.getString("publisher_name"));
        book.setCategoryName(rs.getString("category_name"));
        book.setAvailableCopies(rs.getInt("available_copies"));
        return book;
    }
}
