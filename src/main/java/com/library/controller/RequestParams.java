package com.library.controller;

import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;

/**
 * Small request-parsing helpers shared by the servlets.
 *
 * <p>Malformed values are recorded in the supplied field-error map instead of throwing, so
 * one submission can report several problems at once. Missing values stay {@code null} and
 * are validated by the service layer.
 */
final class RequestParams {

    private RequestParams() {
    }

    /** Returns the trimmed parameter value, or {@code null} when blank or absent. */
    static String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** Returns the raw parameter value, or {@code null}; useful when preserving user input. */
    static String raw(HttpServletRequest request, String name) {
        return request.getParameter(name);
    }

    /** Parses an optional integer, recording a field error when malformed. */
    static Integer integer(HttpServletRequest request, String name, Map<String, String> errors) {
        String value = text(request, name);
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            errors.put(name, "Enter a valid number.");
            return null;
        }
    }

    /** Parses an optional ISO date ({@code yyyy-MM-dd}), recording a field error when malformed. */
    static LocalDate date(HttpServletRequest request, String name, Map<String, String> errors) {
        String value = text(request, name);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            errors.put(name, "Enter a valid date in yyyy-MM-dd format.");
            return null;
        }
    }

    /** Parses an optional enum value case-insensitively, recording a field error when malformed. */
    static <E extends Enum<E>> E enumValue(HttpServletRequest request, String name,
                                           Class<E> type, Map<String, String> errors) {
        String value = text(request, name);
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            errors.put(name, "Select a valid value.");
            return null;
        }
    }

    /**
     * Returns the zero-based page index. Malformed or negative values fall back to the
     * first page; the criteria class enforces the same bounds.
     */
    static int page(HttpServletRequest request) {
        String value = text(request, "page");
        if (value == null) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Returns a required positive id or {@code null} when absent/malformed/non-positive. */
    static Integer positiveId(HttpServletRequest request, String name) {
        String value = text(request, name);
        if (value == null) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
