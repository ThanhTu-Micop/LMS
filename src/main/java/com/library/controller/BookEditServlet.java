package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.NotFoundException;
import com.library.exception.ValidationException;
import com.library.model.Author;
import com.library.model.Book;
import com.library.service.BookService;
import com.library.service.impl.BookServiceImpl;
import com.library.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for {@code GET/POST /books/edit?id=}. The form POST keeps the id in the query
 * string, then redirects to the detail page after a successful update.
 */
public class BookEditServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "books/form.jsp";

    private final BookService bookService;

    public BookEditServlet() {
        this(new BookServiceImpl());
    }

    public BookEditServlet(BookService bookService) {
        this.bookService = bookService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer bookId = RequestParams.positiveId(request, "id");
        if (bookId == null) {
            handleNotFound(request, response, new NotFoundException("Book was not found."));
            return;
        }
        try {
            Book book = bookService.getBookById(bookId);
            BookCreateServlet.prepareForm(bookService, request, book, authorIds(book), 0);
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
        Integer bookId = RequestParams.positiveId(request, "id");
        if (bookId == null) {
            handleNotFound(request, response, new NotFoundException("Book was not found."));
            return;
        }

        Map<String, String> errors = new LinkedHashMap<>();
        Book book = BookCreateServlet.readBook(request, bookId, errors);
        List<Integer> authorIds = BookCreateServlet.readAuthorIds(request, errors);

        try {
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            bookService.updateBook(book, authorIds);
            Flash.success(request, "Book updated successfully.");
            redirect(request, response, "/books/view?id=" + bookId);
        } catch (ValidationException e) {
            applyValidationErrors(request, response, e);
            try {
                BookCreateServlet.prepareForm(bookService, request, book, authorIds, 0);
            } catch (DataAccessException dataAccessException) {
                handleUnexpected(request, response, dataAccessException);
                return;
            }
            forward(request, response, VIEW);
        } catch (NotFoundException e) {
            handleNotFound(request, response, e);
        } catch (BusinessRuleException e) {
            handleBusinessRule(request, response, e);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
        }
    }

    private static List<Integer> authorIds(Book book) {
        List<Integer> ids = new ArrayList<>();
        for (Author author : book.getAuthors()) {
            if (author.getAuthorId() != null) {
                ids.add(author.getAuthorId());
            }
        }
        return ids;
    }
}
