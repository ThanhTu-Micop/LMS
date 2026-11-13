package com.library.controller;

import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.criteria.MemberSearchCriteria;
import com.library.model.enums.MemberStatus;
import com.library.service.MemberService;
import com.library.service.impl.MemberServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for {@code GET /members}: search by code/name and status, with pagination.
 */
public class MemberListServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "members/list.jsp";

    private final MemberService memberService;

    public MemberListServlet() {
        this(new MemberServiceImpl());
    }

    public MemberListServlet(MemberService memberService) {
        this.memberService = memberService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        MemberSearchCriteria criteria = new MemberSearchCriteria();
        try {
            applyFilters(request, criteria);
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            request.setAttribute("globalError", e.firstMessage());
        }

        request.setAttribute("criteria", criteria);
        try {
            request.setAttribute("memberPage", memberService.searchMembers(criteria));
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }

    private static void applyFilters(HttpServletRequest request, MemberSearchCriteria criteria) {
        Map<String, String> errors = new LinkedHashMap<>();
        criteria.setKeyword(RequestParams.text(request, "keyword"));
        criteria.setStatus(RequestParams.enumValue(request, "status", MemberStatus.class, errors));
        criteria.setPage(RequestParams.page(request));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
