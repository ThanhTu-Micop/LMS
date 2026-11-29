package com.library.service;

import com.library.model.Member;
import com.library.model.Page;
import com.library.model.criteria.MemberSearchCriteria;

import java.util.List;

/**
 * Business operations for library members.
 *
 * <p>The service owns transaction boundaries for registration and updates. A member may not
 * be moved to {@code INACTIVE} while active loans exist.
 */
public interface MemberService {

    /** Returns one page of members matching the supplied filters; never {@code null}. */
    Page<Member> searchMembers(MemberSearchCriteria criteria);

    /**
     * Loads one member, including the active-loan count.
     *
     * @throws com.library.exception.NotFoundException when the id does not exist
     */
    Member getMemberById(int memberId);

    /**
     * Registers a member after validating the member code and optional email uniqueness.
     *
     * @return the generated member id
     */
    int createMember(Member member);

    /**
     * Updates a member record.
     *
     * @throws com.library.exception.NotFoundException     when the member does not exist
     * @throws com.library.exception.BusinessRuleException when deactivation is requested
     *                                                      while active loans exist
     */
    void updateMember(Member member);

    /** Returns every ACTIVE member for borrow/history forms. */
    List<Member> listActiveMembers();
}
