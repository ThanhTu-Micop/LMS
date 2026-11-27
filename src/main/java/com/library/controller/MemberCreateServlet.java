package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.Member;
import com.library.model.enums.MemberStatus;
import com.library.service.MemberService;
import com.library.service.impl.MemberServiceImpl;
import com.library.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for {@code GET/POST /members/new}. Registration redirects to the member list
 * after success; validation failures return to the form with HTTP 400.
 */
public class MemberCreateServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "members/form.jsp";

    private final MemberService memberService;

    public MemberCreateServlet() {
        this(new MemberServiceImpl());
    }

    public MemberCreateServlet(MemberService memberService) {
        this.memberService = memberService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Member member = new Member();
        member.setStatus(MemberStatus.ACTIVE);
        request.setAttribute("member", member);
        forward(request, response, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, String> errors = new LinkedHashMap<>();
        Member member = readMember(request, null, errors);
        try {
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            memberService.createMember(member);
            Flash.success(request, "Member registered successfully.");
            redirect(request, response, "/members");
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            request.setAttribute("member", member);
            forward(request, response, VIEW);
        } catch (BusinessRuleException e) {
            handleBusinessRule(request, response, e);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
        }
    }

    static Member readMember(HttpServletRequest request, Integer memberId,
                             Map<String, String> errors) {
        Member member = new Member();
        member.setMemberId(memberId);
        member.setMemberCode(RequestParams.text(request, "memberCode"));
        member.setFullName(RequestParams.text(request, "fullName"));
        member.setEmail(RequestParams.text(request, "email"));
        member.setStatus(RequestParams.enumValue(request, "status", MemberStatus.class, errors));
        return member;
    }
}
