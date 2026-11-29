package com.library.dao.jdbc;

import com.library.dao.PublisherDAO;
import com.library.exception.DataAccessException;
import com.library.model.Page;
import com.library.model.Publisher;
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
 * JDBC implementation of {@link PublisherDAO}.
 *
 * <p>Handwritten SQL through JDBC; no ORM. The DAO never commits, rolls back, or closes the
 * caller's connection, so every method participates in the service transaction.
 */
public class JdbcPublisherDAO implements PublisherDAO {

    private static final String FIND_BY_ID =
            "SELECT publisher_id, name, created_at FROM publishers WHERE publisher_id = ?";

    private static final String COUNT_SEARCH_BASE =
            "SELECT COUNT(*) FROM publishers WHERE 1 = 1";

    private static final String SEARCH_BASE =
            "SELECT publisher_id, name, created_at FROM publishers WHERE 1 = 1";

    private static final String INSERT =
            "INSERT INTO publishers (name) VALUES (?)";

    private static final String UPDATE =
            "UPDATE publishers SET name = ? WHERE publisher_id = ?";

    private static final String DELETE =
            "DELETE FROM publishers WHERE publisher_id = ?";

    private static final String NAME_EXISTS =
            "SELECT COUNT(*) FROM publishers WHERE name = ? AND publisher_id <> ?";

    @Override
    public Optional<Publisher> findById(Connection c, int publisherId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {
            ps.setInt(1, publisherId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPublisher(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find publisher by id: " + publisherId, e);
        }
    }

    @Override
    public Page<Publisher> search(Connection c, BookSearchCriteria criteria) {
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
            throw new DataAccessException("Failed to search publishers", e);
        }

        List<Publisher> publishers = new ArrayList<>();
        if (total > 0) {
            dataSql.append(" ORDER BY publisher_id LIMIT ? OFFSET ?");
            List<Object> dataParams = new ArrayList<>(filterParams);
            dataParams.add(criteria.getSize());
            dataParams.add((long) criteria.getPage() * criteria.getSize());
            try (PreparedStatement ps = c.prepareStatement(dataSql.toString())) {
                bindAll(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        publishers.add(mapPublisher(rs));
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to search publishers", e);
            }
        }
        return new Page<>(publishers, total, criteria.getPage(), criteria.getSize());
    }

    @Override
    public int insert(Connection c, Publisher publisher) {
        String message = "Failed to insert publisher: " + publisher.getName();
        try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, publisher.getName());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException(message + ": no rows affected");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException(message + ": no generated key");
                }
                publisher.setPublisherId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        return 1;
    }

    @Override
    public void update(Connection c, Publisher publisher) {
        String message = "Failed to update publisher id=" + publisher.getPublisherId();
        int affected;
        try (PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, publisher.getName());
            ps.setInt(2, publisher.getPublisherId());
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public void delete(Connection c, int publisherId) {
        String message = "Failed to delete publisher id=" + publisherId;
        int affected;
        try (PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, publisherId);
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public boolean nameExists(Connection c, String name, Integer excludePublisherId) {
        int excluded = excludePublisherId != null ? excludePublisherId : -1;
        try (PreparedStatement ps = c.prepareStatement(NAME_EXISTS)) {
            ps.setString(1, name);
            ps.setInt(2, excluded);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check publisher name exists: " + name, e);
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

    private static Publisher mapPublisher(ResultSet rs) throws SQLException {
        Publisher publisher = new Publisher();
        publisher.setPublisherId(rs.getInt("publisher_id"));
        publisher.setName(rs.getString("name"));
        publisher.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return publisher;
    }
}
