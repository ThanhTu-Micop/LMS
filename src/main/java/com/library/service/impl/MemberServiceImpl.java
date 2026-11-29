package com.library.service.impl;

import com.library.config.ConnectionFactory;
import com.library.config.DatabaseConnectionFactory;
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
import java.util.regex.Pattern;

/**
 * Member business logic: search, detail, create, update, and active-member lookup.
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
        this(new DatabaseConnectionFactory());
    }

    public MemberServiceImpl(ConnectionFactory connectionFactory) {
        this.memberDAO = new JdbcMemberDAO();
        this.connectionFactory = connectionFactory;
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
            Member member = memberDAO.findById(connection, memberId).orElse(null);
            if (member == null) {
                throw new NotFoundException("Member " + memberId + " was not found.");
            }
            return member;
        } catch (SQLException e) {
            throw new DataAccessException("Could not open a database connection to load member " + memberId, e);
        }
    }

    @Override
    public int createMember(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member must not be null.");
        }

        Connection connection = null;
        try {
            connection = TransactionManager.begin(connectionFactory);

            validateMember(connection, member, null);
            memberDAO.insert(connection, member);

            TransactionManager.commit(connection);
            return member.getMemberId();
        } catch (DataAccessException e) {
            TransactionManager.rollback(connection);
            throw translateWriteFailure(e);
        } catch (SQLException e) {
            TransactionManager.rollback(connection);
            throw new DataAccessException("Could not create member", e);
        } catch (RuntimeException e) {
            TransactionManager.rollback(connection);
            throw e;
        } finally {
            TransactionManager.close(connection);
        }
    }

    @Override
    public void updateMember(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member must not be null.");
        }
        if (member.getMemberId() == null) {
            throw new ValidationException("id", "Select a member to update.");
        }

        Connection connection = null;
        try {
            connection = TransactionManager.begin(connectionFactory);

            Member existing = memberDAO.findByIdForUpdate(connection, member.getMemberId()).orElse(null);
            if (existing == null) {
                throw new NotFoundException("Member " + member.getMemberId() + " was not found.");
            }
            validateMember(connection, member, member.getMemberId());
            if (MemberStatus.INACTIVE == member.getStatus() && existing.getActiveLoanCount() > 0) {
                throw new BusinessRuleException(
                        "This member cannot be deactivated while active loans exist.");
            }

            memberDAO.update(connection, member);

            TransactionManager.commit(connection);
        } catch (DataAccessException e) {
            TransactionManager.rollback(connection);
            throw translateWriteFailure(e);
        } catch (SQLException e) {
            TransactionManager.rollback(connection);
            throw new DataAccessException("Could not update member", e);
        } catch (RuntimeException e) {
            TransactionManager.rollback(connection);
            throw e;
        } finally {
            TransactionManager.close(connection);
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
