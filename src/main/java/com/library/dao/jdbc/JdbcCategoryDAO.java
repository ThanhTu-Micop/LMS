package com.library.dao.jdbc;

import com.library.dao.CategoryDAO;
import com.library.exception.DataAccessException;
import com.library.model.Category;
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
 * JDBC implementation of {@link CategoryDAO}.
 *
 * <p>Handwritten SQL through JDBC; no ORM. Category names are unique case-insensitively,
 * matching the {@code ux_categories_name_lower} index. The DAO never commits, rolls back, or
 * closes the caller's connection.
 */
public class JdbcCategoryDAO implements CategoryDAO {

    private static final String FIND_BY_ID =
            "SELECT category_id, name, created_at FROM categories WHERE category_id = ?";

    private static final String COUNT_SEARCH_BASE =
            "SELECT COUNT(*) FROM categories WHERE 1 = 1";

    private static final String SEARCH_BASE =
            "SELECT category_id, name, created_at FROM categories WHERE 1 = 1";

    private static final String INSERT =
            "INSERT INTO categories (name) VALUES (?)";

    private static final String UPDATE =
            "UPDATE categories SET name = ? WHERE category_id = ?";

    private static final String DELETE =
            "DELETE FROM categories WHERE category_id = ?";

    private static final String NAME_EXISTS =
            "SELECT COUNT(*) FROM categories WHERE LOWER(name) = LOWER(?) AND category_id <> ?";

    @Override
    public Optional<Category> findById(Connection c, int categoryId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCategory(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find category by id: " + categoryId, e);
        }
    }

    @Override
    public Page<Category> search(Connection c, BookSearchCriteria criteria) {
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
            throw new DataAccessException("Failed to search categories", e);
        }

        List<Category> categories = new ArrayList<>();
        if (total > 0) {
            dataSql.append(" ORDER BY category_id LIMIT ? OFFSET ?");
            List<Object> dataParams = new ArrayList<>(filterParams);
            dataParams.add(criteria.getSize());
            dataParams.add((long) criteria.getPage() * criteria.getSize());
            try (PreparedStatement ps = c.prepareStatement(dataSql.toString())) {
                bindAll(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        categories.add(mapCategory(rs));
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to search categories", e);
            }
        }
        return new Page<>(categories, total, criteria.getPage(), criteria.getSize());
    }

    @Override
    public int insert(Connection c, Category category) {
        String message = "Failed to insert category: " + category.getName();
        try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, category.getName());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException(message + ": no rows affected");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException(message + ": no generated key");
                }
                category.setCategoryId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        return 1;
    }

    @Override
    public void update(Connection c, Category category) {
        String message = "Failed to update category id=" + category.getCategoryId();
        int affected;
        try (PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, category.getName());
            ps.setInt(2, category.getCategoryId());
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public void delete(Connection c, int categoryId) {
        String message = "Failed to delete category id=" + categoryId;
        int affected;
        try (PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, categoryId);
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public boolean nameExists(Connection c, String name, Integer excludeCategoryId) {
        int excluded = excludeCategoryId != null ? excludeCategoryId : -1;
        try (PreparedStatement ps = c.prepareStatement(NAME_EXISTS)) {
            ps.setString(1, name);
            ps.setInt(2, excluded);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check category name exists: " + name, e);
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

    private static Category mapCategory(ResultSet rs) throws SQLException {
        Category category = new Category();
        category.setCategoryId(rs.getInt("category_id"));
        category.setName(rs.getString("name"));
        category.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return category;
    }
}
