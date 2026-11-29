package com.library.dao.jdbc;

import com.library.dao.AuthorDAO;
import com.library.exception.DataAccessException;
import com.library.model.Author;
import com.library.model.Page;
import com.library.model.criteria.BookSearchCriteria;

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
 * JDBC implementation of {@link AuthorDAO}.
 *
 * <p>Handwritten SQL through JDBC; no ORM. The DAO never commits, rolls back, or closes the
 * caller's connection, so every method participates in the service transaction.
 */
public class JdbcAuthorDAO implements AuthorDAO {

    private static final String FIND_BY_ID =
            "SELECT author_id, name, created_at FROM authors WHERE author_id = ?";

    private static final String COUNT_SEARCH_BASE =
            "SELECT COUNT(*) FROM authors WHERE 1 = 1";

    private static final String SEARCH_BASE =
            "SELECT author_id, name, created_at FROM authors WHERE 1 = 1";

    private static final String INSERT =
            "INSERT INTO authors (name) VALUES (?)";

    private static final String UPDATE =
            "UPDATE authors SET name = ? WHERE author_id = ?";

    private static final String DELETE =
            "DELETE FROM authors WHERE author_id = ?";

    private static final String NAME_EXISTS =
            "SELECT COUNT(*) FROM authors WHERE name = ? AND author_id <> ?";

    @Override
    public Optional<Author> findById(Connection c, int authorId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {
            ps.setInt(1, authorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapAuthor(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find author by id: " + authorId, e);
        }
    }

    @Override
    public Page<Author> search(Connection c, BookSearchCriteria criteria) {
        StringBuilder countSql = new StringBuilder(COUNT_SEARCH_BASE);
        StringBuilder dataSql = new StringBuilder(SEARCH_BASE);
        List<Object> filterParams = new ArrayList<>();

        if (criteria.getKeyword() != null && !criteria.getKeyword().trim().isEmpty()) {
            String clause = " AND LOWER(name) LIKE LOWER(?)";
            countSql.append(clause);
            dataSql.append(clause);
            filterParams.add(likePattern(criteria.getKeyword()));
        }

        long total = 0;
        try (PreparedStatement ps = c.prepareStatement(countSql.toString())) {
            bindAll(ps, filterParams);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    total = rs.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to search authors", e);
        }

        List<Author> authors = new ArrayList<>();
        if (total > 0) {
            dataSql.append(" ORDER BY author_id LIMIT ? OFFSET ?");
            List<Object> dataParams = new ArrayList<>(filterParams);
            dataParams.add(criteria.getSize());
            dataParams.add((long) criteria.getPage() * criteria.getSize());
            try (PreparedStatement ps = c.prepareStatement(dataSql.toString())) {
                bindAll(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        authors.add(mapAuthor(rs));
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to search authors", e);
            }
        }
        return new Page<>(authors, total, criteria.getPage(), criteria.getSize());
    }

    @Override
    public int insert(Connection c, Author author) {
        String message = "Failed to insert author: " + author.getName();
        try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, author.getName());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException(message + ": no rows affected");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException(message + ": no generated key");
                }
                author.setAuthorId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        return 1;
    }

    @Override
    public void update(Connection c, Author author) {
        String message = "Failed to update author id=" + author.getAuthorId();
        int affected;
        try (PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, author.getName());
            ps.setInt(2, author.getAuthorId());
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public void delete(Connection c, int authorId) {
        String message = "Failed to delete author id=" + authorId;
        int affected;
        try (PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, authorId);
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public boolean nameExists(Connection c, String name, Integer excludeAuthorId) {
        int excluded = excludeAuthorId != null ? excludeAuthorId : -1;
        try (PreparedStatement ps = c.prepareStatement(NAME_EXISTS)) {
            ps.setString(1, name);
            ps.setInt(2, excluded);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check author name exists: " + name, e);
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

    private static Author mapAuthor(ResultSet rs) throws SQLException {
        Author author = new Author();
        author.setAuthorId(rs.getInt("author_id"));
        author.setName(rs.getString("name"));
        author.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return author;
    }
}
