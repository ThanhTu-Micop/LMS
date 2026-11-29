package com.library.dao.jdbc;

import com.library.dao.MemberDAO;
import com.library.exception.DataAccessException;
import com.library.model.Member;
import com.library.model.Page;
import com.library.model.criteria.MemberSearchCriteria;
import com.library.model.enums.MemberStatus;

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
 * JDBC implementation of {@link MemberDAO}.
 *
 * <p>Handwritten SQL through JDBC; no ORM. Email uniqueness is case-insensitive, blank
 * emails are normalized to {@code NULL}, and list reads include the active-loan count. The
 * DAO never commits, rolls back, or closes the caller's connection.
 */
public class JdbcMemberDAO implements MemberDAO {

    private static final String STATUS_ACTIVE = MemberStatus.ACTIVE.name();

    private static final String SELECT_COLUMNS =
            "SELECT m.member_id, m.member_code, m.full_name, m.email, m.status, m.created_at, " +
            "(SELECT COUNT(*) FROM loans l " +
            " WHERE l.member_id = m.member_id AND l.return_date IS NULL) AS active_loan_count " +
            "FROM members m ";

    private static final String FIND_BY_ID = SELECT_COLUMNS + "WHERE m.member_id = ?";

    private static final String FIND_BY_ID_FOR_UPDATE = SELECT_COLUMNS + "WHERE m.member_id = ? FOR UPDATE";

    private static final String COUNT_SEARCH_BASE =
            "SELECT COUNT(*) FROM members m WHERE 1 = 1";

    private static final String SEARCH_BASE = SELECT_COLUMNS + "WHERE 1 = 1";

    private static final String FIND_ALL_ACTIVE =
            SELECT_COLUMNS + "WHERE m.status = '" + STATUS_ACTIVE + "' ORDER BY m.member_id";

    private static final String INSERT =
            "INSERT INTO members (member_code, full_name, email, status) VALUES (?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE members SET member_code = ?, full_name = ?, email = ?, status = ? WHERE member_id = ?";

    private static final String MEMBER_CODE_EXISTS =
            "SELECT COUNT(*) FROM members WHERE member_code = ? AND member_id <> ?";

    private static final String EMAIL_EXISTS =
            "SELECT COUNT(*) FROM members WHERE LOWER(email) = LOWER(?) AND member_id <> ?";

    @Override
    public Optional<Member> findById(Connection c, int memberId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapMember(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find member by id: " + memberId, e);
        }
    }

    @Override
    public Optional<Member> findByIdForUpdate(Connection c, int memberId) {
        try (PreparedStatement ps = c.prepareStatement(FIND_BY_ID_FOR_UPDATE)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapMember(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find member by id for update: " + memberId, e);
        }
    }

    @Override
    public Page<Member> search(Connection c, MemberSearchCriteria criteria) {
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
            throw new DataAccessException("Failed to search members", e);
        }

        List<Member> members = new ArrayList<>();
        if (total > 0) {
            dataSql.append(" ORDER BY m.member_id LIMIT ? OFFSET ?");
            List<Object> dataParams = new ArrayList<>(filterParams);
            dataParams.add(criteria.getSize());
            dataParams.add((long) criteria.getPage() * criteria.getSize());
            try (PreparedStatement ps = c.prepareStatement(dataSql.toString())) {
                bindAll(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        members.add(mapMember(rs));
                    }
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to search members", e);
            }
        }
        return new Page<>(members, total, criteria.getPage(), criteria.getSize());
    }

    @Override
    public List<Member> findAllActive(Connection c) {
        List<Member> members = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(FIND_ALL_ACTIVE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                members.add(mapMember(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find all active members", e);
        }
        return members;
    }

    @Override
    public int insert(Connection c, Member member) {
        String message = "Failed to insert member: " + member.getMemberCode();
        try (PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getMemberCode());
            ps.setString(2, member.getFullName());
            ps.setString(3, normalizeEmail(member.getEmail()));
            ps.setString(4, statusName(member.getStatus()));
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException(message + ": no rows affected");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException(message + ": no generated key");
                }
                member.setMemberId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        return 1;
    }

    @Override
    public void update(Connection c, Member member) {
        String message = "Failed to update member id=" + member.getMemberId();
        int affected;
        try (PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, member.getMemberCode());
            ps.setString(2, member.getFullName());
            ps.setString(3, normalizeEmail(member.getEmail()));
            ps.setString(4, statusName(member.getStatus()));
            ps.setInt(5, member.getMemberId());
            affected = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(message, e);
        }
        if (affected == 0) {
            throw new DataAccessException(message + ": no rows affected");
        }
    }

    @Override
    public boolean memberCodeExists(Connection c, String code, Integer excludeMemberId) {
        int excluded = excludeMemberId != null ? excludeMemberId : -1;
        try (PreparedStatement ps = c.prepareStatement(MEMBER_CODE_EXISTS)) {
            ps.setString(1, code);
            ps.setInt(2, excluded);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check member code exists: " + code, e);
        }
    }

    @Override
    public boolean emailExists(Connection c, String email, Integer excludeMemberId) {
        String normalized = normalizeEmail(email);
        if (normalized == null) {
            return false;
        }
        int excluded = excludeMemberId != null ? excludeMemberId : -1;
        try (PreparedStatement ps = c.prepareStatement(EMAIL_EXISTS)) {
            ps.setString(1, normalized);
            ps.setInt(2, excluded);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check email exists: " + normalized, e);
        }
    }

    private void appendFilters(StringBuilder countSql, StringBuilder dataSql,
                               MemberSearchCriteria criteria, List<Object> params) {
        if (criteria.getKeyword() != null && !criteria.getKeyword().trim().isEmpty()) {
            String clause = " AND (LOWER(m.full_name) LIKE LOWER(?) OR LOWER(m.member_code) LIKE LOWER(?))";
            countSql.append(clause);
            dataSql.append(clause);
            String like = likePattern(criteria.getKeyword());
            params.add(like);
            params.add(like);
        }
        if (criteria.getStatus() != null) {
            String clause = " AND m.status = ?";
            countSql.append(clause);
            dataSql.append(clause);
            params.add(criteria.getStatus().name());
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

    private static String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        String trimmed = email.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String statusName(MemberStatus status) {
        return status != null ? status.name() : MemberStatus.ACTIVE.name();
    }

    private static Member mapMember(ResultSet rs) throws SQLException {
        Member member = new Member();
        member.setMemberId(rs.getInt("member_id"));
        member.setMemberCode(rs.getString("member_code"));
        member.setFullName(rs.getString("full_name"));
        member.setEmail(rs.getString("email"));
        String status = rs.getString("status");
        member.setStatus(status != null ? MemberStatus.valueOf(status) : null);
        member.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        member.setActiveLoanCount(rs.getLong("active_loan_count"));
        return member;
    }
}
