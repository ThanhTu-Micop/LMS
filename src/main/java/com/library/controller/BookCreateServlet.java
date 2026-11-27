package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.ValidationException;
import com.library.model.Book;
import com.library.service.BookService;
import com.library.service.impl.BookServiceImpl;
import com.library.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for {@code GET/POST /books/new}.
 *
 * <p>GET renders the empty form. POST validates the input, delegates the transaction to
 * {@link BookService}, and redirects to the detail page after success (POST/Redirect/GET).
 * Validation failures are forwarded back to the form with HTTP 400.
 */
public class BookCreateServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "books/form.jsp";

    private final BookService bookService;

    public BookCreateServlet() {
        this(new BookServiceImpl());
    }

    public BookCreateServlet(BookService bookService) {
        this.bookService = bookService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            prepareForm(bookService, request, new Book(), Collections.emptyList(), 0);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, String> errors = new LinkedHashMap<>();
        Book book = readBook(request, null, errors);
        List<Integer> authorIds = readAuthorIds(request, errors);
        Integer parsedCopyCount = RequestParams.integer(request, "initialCopyCount", errors);
        int initialCopyCount = parsedCopyCount != null ? parsedCopyCount : 0;

        try {
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            int bookId = bookService.createBook(book, authorIds, initialCopyCount);
            Flash.success(request, "Book created successfully.");
            redirect(request, response, "/books/view?id=" + bookId);
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            try {
                prepareForm(bookService, request, book, authorIds, initialCopyCount);
            } catch (DataAccessException dataAccessException) {
                handleUnexpected(request, response, dataAccessException);
                return;
            }
            forward(request, response, VIEW);
        } catch (BusinessRuleException e) {
            handleBusinessRule(request, response, e);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
        }
    }

    static void prepareForm(BookService bookService, HttpServletRequest request, Book book,
                            List<Integer> authorIds, int initialCopyCount) {
        request.setAttribute("book", book);
        request.setAttribute("authorIds", authorIds);
        request.setAttribute("initialCopyCount", initialCopyCount);
        request.setAttribute("publishers", bookService.listPublishers());
        request.setAttribute("categories", bookService.listCategories());
        request.setAttribute("authors", bookService.listAuthors());
    }

    static Book readBook(HttpServletRequest request, Integer bookId, Map<String, String> errors) {
        Book book = new Book();
        book.setBookId(bookId);
        book.setIsbn(RequestParams.text(request, "isbn"));
        book.setTitle(RequestParams.text(request, "title"));
        book.setPublisherId(RequestParams.integer(request, "publisherId", errors));
        book.setCategoryId(RequestParams.integer(request, "categoryId", errors));
        book.setPublicationYear(RequestParams.integer(request, "publicationYear", errors));
        return book;
    }

    static List<Integer> readAuthorIds(HttpServletRequest request, Map<String, String> errors) {
        String[] values = request.getParameterValues("authorIds");
        if (values == null || values.length == 0) {
            return Collections.emptyList();
        }
        List<Integer> authorIds = new ArrayList<>();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) {
                continue;
            }
            try {
                authorIds.add(Integer.valueOf(value.trim()));
            } catch (NumberFormatException e) {
                errors.put("authorIds", "Select valid authors.");
            }
        }
        return authorIds;
    }
}
