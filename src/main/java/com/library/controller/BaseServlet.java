package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Shared controller mechanics: view forwarding, redirects, and the documented error
 * mapping.
 *
 * <p>Expected failures use these status codes:
 * <ul>
 *   <li>{@link ValidationException} - HTTP 400, with field and global errors exposed for
 *       the form view</li>
 *   <li>{@link NotFoundException} - HTTP 404</li>
 *   <li>{@link BusinessRuleException} - HTTP 409</li>
 *   <li>unexpected failure - HTTP 500, logged server-side, generic message to the user</li>
 * </ul>
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW_PREFIX = "/WEB-INF/views/";
    private static final String GENERIC_ERROR_MESSAGE =
            "An unexpected error occurred. Please try again later.";

    protected void forward(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher(VIEW_PREFIX + view).forward(request, response);
    }

    protected void redirect(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        response.sendRedirect(response.encodeRedirectURL(request.getContextPath() + path));
    }

    /**
     * Copies validation messages to the request for the form JSP and sets HTTP 400.
     */
    protected void applyValidationErrors(HttpServletRequest request, HttpServletResponse response,
                                         ValidationException exception) {
        if (!exception.getFieldErrors().isEmpty()) {
            request.setAttribute("fieldErrors", exception.getFieldErrors());
        }
        if (!exception.getGlobalErrors().isEmpty()) {
            request.setAttribute("globalErrors", exception.getGlobalErrors());
            request.setAttribute("globalError", exception.getGlobalErrors().get(0));
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    protected void handleNotFound(HttpServletRequest request, HttpServletResponse response,
                                  NotFoundException exception) throws IOException {
        request.setAttribute("globalError", exception.getMessage());
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    protected void handleBusinessRule(HttpServletRequest request, HttpServletResponse response,
                                      BusinessRuleException exception) throws IOException {
        request.setAttribute("globalError", exception.getMessage());
        response.sendError(HttpServletResponse.SC_CONFLICT);
    }

    /**
     * Logs the failure server-side and renders the generic error page. The exception message
     * is never exposed to the user.
     */
    protected void handleUnexpected(HttpServletRequest request, HttpServletResponse response,
                                    Throwable exception) throws IOException {
        getServletContext().log("Unexpected controller failure: " + request.getRequestURI(), exception);
        request.setAttribute("globalError", GENERIC_ERROR_MESSAGE);
        response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }
}
