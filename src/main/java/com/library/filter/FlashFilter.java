package com.library.filter;

import com.library.util.Flash;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Moves pending flash messages from the session to request attributes exactly once.
 *
 * <p>JSPs read {@code flashSuccess} and {@code flashError}. Consuming the session values
 * here means a refresh does not repeat the same message.
 */
public class FlashFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
        // No configuration required.
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            String success = Flash.takeSuccess(session);
            String error = Flash.takeError(session);
            if (success != null) {
                httpRequest.setAttribute("flashSuccess", success);
            }
            if (error != null) {
                httpRequest.setAttribute("flashError", error);
            }
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // No resources to release.
    }
}
