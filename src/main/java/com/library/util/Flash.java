package com.library.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Stores one-time feedback messages in the session so they survive a POST/Redirect/GET
 * round trip.
 *
 * <p>{@code FlashFilter} copies and removes the values on the next request, exposing them
 * as {@code flashSuccess} and {@code flashError}.
 */
public final class Flash {

    static final String SESSION_SUCCESS = "flash.success";
    static final String SESSION_ERROR = "flash.error";

    private Flash() {
    }

    public static void success(HttpServletRequest request, String message) {
        session(request).setAttribute(SESSION_SUCCESS, message);
    }

    public static void error(HttpServletRequest request, String message) {
        session(request).setAttribute(SESSION_ERROR, message);
    }

    /** Reads and removes the pending success message, or returns {@code null}. */
    public static String takeSuccess(HttpSession session) {
        return take(session, SESSION_SUCCESS);
    }

    /** Reads and removes the pending error message, or returns {@code null}. */
    public static String takeError(HttpSession session) {
        return take(session, SESSION_ERROR);
    }

    private static String take(HttpSession session, String key) {
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(key);
        session.removeAttribute(key);
        return value instanceof String ? (String) value : null;
    }

    private static HttpSession session(HttpServletRequest request) {
        return request.getSession(true);
    }
}
