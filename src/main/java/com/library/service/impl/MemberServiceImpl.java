package com.library.service.impl;

import com.library.config.ConnectionFactory;
import com.library.config.DatabaseConnection;
import com.library.dao.MemberDAO;
import com.library.dao.jdbc.JdbcMemberDAO;
import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.NotFoundException;
import com.library.exception.ValidationException;
import com.library.model.Member;
import com.library.model.Page;
import com.library.model.criteria.MemberSearchCriteria;
import com.library.model.enums.MemberStatus;
import com.library.service.MemberService;
import com.library.util.SqlStateMapper;
import com.library.util.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Default {@link MemberService} implementation.
 *
 * <p>Registration and update run inside one transaction. Uniqueness is checked before the
 * INSERT/UPDATE and the database unique indexes remain the final backstop.
 */
public class MemberServiceImpl implements MemberService {

    private static final int MAX_MEMBER_CODE_LENGTH = 50;
    private static final int MAX_FULL_NAME_LENGTH = 255;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final MemberDAO memberDAO;
    private final ConnectionFactory connectionFactory;

    public MemberServiceImpl() {
        this(() -> DatabaseConnection.getConnection());
    }

    public MemberServiceImpl(ConnectionFactory connectionFactory) {
        this(new JdbcMemberDAO(), connectionFactory);
    }

    public MemberServiceImpl(MemberDAO memberDAO) {
        this(memberDAO, () -> DatabaseConnection.getConnection());
    }

    public MemberServiceImpl(MemberDAO memberDAO, ConnectionFactory connectionFactory) {
        this.memberDAO = Objects.requireNonNull(memberDAO, "memberDAO must not be null");
        this.connectionFactory = Objects.requireNonNull(connectionFactory,
                "connectionFactory must not be null");
    }

    @Override
    public Page<Member> searchMembers(MemberSearchCriteria criteria) {
        MemberSearchCriteria effective = criteria != null ? criteria : new MemberSearchCriteria();
        try (Connection connection = connectionFactory.open()) {
            return memberDAO.search(connection, effective);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to search members", e);
        }
    }

    @Override
    public Member getMemberById(int memberId) {
        try (Connection connection = connectionFactory.open()) {
            return memberDAO.findById(connection, memberId)
                    .orElseThrow(() -> new NotFoundException("Member " + memberId + " was not found."));
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to load member " + memberId, e);
        }
    }

    @Override
    public int createMember(Member member) {
        Objects.requireNonNull(member, "member must not be null");
        try {
            return TransactionManager.inTransaction(connectionFactory, connection -> {
                validateMember(connection, member, null);
                memberDAO.insert(connection, member);
                return member.getMemberId();
            });
        } catch (DataAccessException e) {
            throw translateWriteFailure(e);
        }
    }

    @Override
    public void updateMember(Member member) {
        Objects.requireNonNull(member, "member must not be null");
        if (member.getMemberId() == null) {
            throw new ValidationException("id", "Select a member to update.");
        }
        try {
            TransactionManager.inTransaction(connectionFactory, connection -> {
                Member existing = memberDAO.findById(connection, member.getMemberId())
                        .orElseThrow(() -> new NotFoundException(
                                "Member " + member.getMemberId() + " was not found."));
                validateMember(connection, member, member.getMemberId());
                if (MemberStatus.INACTIVE == member.getStatus() && existing.getActiveLoanCount() > 0) {
                    throw new BusinessRuleException(
                            "This member cannot be deactivated while active loans exist.");
                }
                memberDAO.update(connection, member);
                return null;
            });
        } catch (DataAccessException e) {
            throw translateWriteFailure(e);
        }
    }

    @Override
    public List<Member> listActiveMembers() {
        try (Connection connection = connectionFactory.open()) {
            return memberDAO.findAllActive(connection);
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to list active members", e);
        }
    }

    private void validateMember(Connection connection, Member member, Integer excludeMemberId) {
        Map<String, String> errors = new LinkedHashMap<>();

        String memberCode = trimToNull(member.getMemberCode());
        if (memberCode == null) {
            errors.put("memberCode", "Member code is required.");
        } else {
            member.setMemberCode(memberCode);
            if (memberCode.length() > MAX_MEMBER_CODE_LENGTH) {
                errors.put("memberCode", "Member code must be at most 50 characters.");
            } else if (memberDAO.memberCodeExists(connection, memberCode, excludeMemberId)) {
                errors.put("memberCode", "A member with this code already exists.");
            }
        }

        String fullName = trimToNull(member.getFullName());
        if (fullName == null) {
            errors.put("fullName", "Full name is required.");
        } else {
            member.setFullName(fullName);
            if (fullName.length() > MAX_FULL_NAME_LENGTH) {
                errors.put("fullName", "Full name must be at most 255 characters.");
            }
        }

        String email = trimToNull(member.getEmail());
        member.setEmail(email);
        if (email != null) {
            if (email.length() > MAX_EMAIL_LENGTH) {
                errors.put("email", "Email must be at most 255 characters.");
            } else if (!EMAIL_PATTERN.matcher(email).matches()) {
                errors.put("email", "Enter a valid email address.");
            } else if (memberDAO.emailExists(connection, email, excludeMemberId)) {
                errors.put("email", "A member with this email already exists.");
            }
        }

        if (member.getStatus() == null) {
            errors.put("status", "Select a status.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private RuntimeException translateWriteFailure(DataAccessException e) {
        if (SqlStateMapper.isUniqueViolation(e)) {
            return new ValidationException(
                    "A member with the same code or email already exists.");
        }
        if (SqlStateMapper.isCheckViolation(e)) {
            return new ValidationException("The submitted member values violate the stored data rules.");
        }
        if (SqlStateMapper.isForeignKeyViolation(e)) {
            return new BusinessRuleException("This member is still referenced by loan history.");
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
