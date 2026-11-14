package com.library.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.UUID;

/**
 * Adds a CSRF token to the session and checks it on unsafe requests.
 */
public class CsrfFilter implements Filter {

    public static final String REQUEST_ATTRIBUTE = "csrfToken";
    public static final String PARAMETER_NAME = "_csrf";
    public static final String HEADER_NAME = "X-CSRF-Token";

    private static final String SESSION_ATTRIBUTE = "csrf.sessionToken";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String token = getOrCreateToken(httpRequest);
        httpRequest.setAttribute(REQUEST_ATTRIBUTE, token);

        if (isUnsafeMethod(httpRequest.getMethod())) {
            String submitted = httpRequest.getParameter(PARAMETER_NAME);
            if (submitted == null || submitted.trim().isEmpty()) {
                submitted = httpRequest.getHeader(HEADER_NAME);
            }
            if (!token.equals(submitted)) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or missing CSRF token.");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private String getOrCreateToken(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing != null) {
            return (String) existing;
        }
        String token = UUID.randomUUID().toString();
        session.setAttribute(SESSION_ATTRIBUTE, token);
        return token;
    }

    private static boolean isUnsafeMethod(String method) {
        return "POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method);
    }
}
