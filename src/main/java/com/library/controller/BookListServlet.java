package com.library.controller;

import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.criteria.BookSearchCriteria;
import com.library.service.BookService;
import com.library.service.impl.BookServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for {@code GET /books}: search, filters, and pagination.
 */
public class BookListServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "books/list.jsp";

    private final BookService bookService;

    public BookListServlet() {
        this(new BookServiceImpl());
    }

    public BookListServlet(BookService bookService) {
        this.bookService = bookService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        BookSearchCriteria criteria = new BookSearchCriteria();
        try {
            applyFilters(request, criteria);
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            request.setAttribute("globalError", e.firstMessage());
        }

        request.setAttribute("criteria", criteria);
        try {
            request.setAttribute("bookPage", bookService.searchBooks(criteria));
            request.setAttribute("publishers", bookService.listPublishers());
            request.setAttribute("categories", bookService.listCategories());
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }

    private static void applyFilters(HttpServletRequest request, BookSearchCriteria criteria) {
        Map<String, String> errors = new LinkedHashMap<>();
        criteria.setKeyword(RequestParams.text(request, "keyword"));
        criteria.setPublisherId(RequestParams.integer(request, "publisherId", errors));
        criteria.setCategoryId(RequestParams.integer(request, "categoryId", errors));
        criteria.setAuthorName(RequestParams.text(request, "authorName"));
        criteria.setAvailableOnly("true".equalsIgnoreCase(request.getParameter("availableOnly"))
                ? Boolean.TRUE : null);
        criteria.setPage(RequestParams.page(request));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
