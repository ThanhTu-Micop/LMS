package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.NotFoundException;
import com.library.exception.ValidationException;
import com.library.model.Member;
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
 * Controller for {@code GET/POST /members/edit?id=}. Attempting to deactivate a member who
 * still has active loans is rejected by the service with HTTP 409.
 */
public class MemberEditServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "members/form.jsp";

    private final MemberService memberService;

    public MemberEditServlet() {
        this(new MemberServiceImpl());
    }

    public MemberEditServlet(MemberService memberService) {
        this.memberService = memberService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer memberId = RequestParams.positiveId(request, "id");
        if (memberId == null) {
            handleNotFound(request, response, new NotFoundException("Member was not found."));
            return;
        }
        try {
            Member member = memberService.getMemberById(memberId);
            request.setAttribute("member", member);
        } catch (NotFoundException e) {
            handleNotFound(request, response, e);
            return;
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer memberId = RequestParams.positiveId(request, "id");
        if (memberId == null) {
            handleNotFound(request, response, new NotFoundException("Member was not found."));
            return;
        }

        Map<String, String> errors = new LinkedHashMap<>();
        Member member = MemberCreateServlet.readMember(request, memberId, errors);
        try {
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            memberService.updateMember(member);
            Flash.success(request, "Member updated successfully.");
            redirect(request, response, "/members");
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            request.setAttribute("member", member);
            forward(request, response, VIEW);
        } catch (NotFoundException e) {
            handleNotFound(request, response, e);
        } catch (BusinessRuleException e) {
            handleBusinessRule(request, response, e);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
        }
    }
}
