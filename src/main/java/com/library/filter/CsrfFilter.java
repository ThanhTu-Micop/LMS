package com.library.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates a session-scoped CSRF token and rejects unsafe requests that do not echo it.
 *
 * <p>The token is exposed as the {@code csrfToken} request attribute (used by the JSP
 * forms and the {@code <meta name="_csrf">} tag) and is kept in the session under a
 * different key. Safe methods pass through after the token is prepared.
 *
 * <p>Unsafe methods ({@code POST}, {@code PUT}, {@code PATCH}, {@code DELETE}) must send
 * the token as the {@code _csrf} parameter or the {@code X-CSRF-Token} header. A mismatch
 * returns HTTP 403 without revealing the expected value.
 */
public class CsrfFilter implements Filter {

    public static final String REQUEST_ATTRIBUTE = "csrfToken";
    public static final String PARAMETER_NAME = "_csrf";
    public static final String HEADER_NAME = "X-CSRF-Token";

    private static final String SESSION_ATTRIBUTE = "csrf.sessionToken";
    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();

    @Override
    public void init(FilterConfig filterConfig) {
        // No configuration required.
    }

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
            if (!matches(token, submitted)) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or missing CSRF token.");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // No resources to release.
    }

    private String getOrCreateToken(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof String && !((String) existing).isEmpty()) {
            return (String) existing;
        }
        synchronized (session) {
            existing = session.getAttribute(SESSION_ATTRIBUTE);
            if (existing instanceof String && !((String) existing).isEmpty()) {
                return (String) existing;
            }
            String token = generateToken();
            session.setAttribute(SESSION_ATTRIBUTE, token);
            return token;
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean isUnsafeMethod(String method) {
        return "POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method);
    }

    private static boolean matches(String expected, String submitted) {
        if (submitted == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8));
    }
}
