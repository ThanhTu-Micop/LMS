package com.library.controller;

import com.library.exception.BusinessRuleException;
import com.library.exception.DataAccessException;
import com.library.exception.NotFoundException;
import com.library.service.BookService;
import com.library.service.impl.BookServiceImpl;
import com.library.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Controller for {@code GET/POST /books/delete}. GET shows the confirmation page; POST
 * performs the transaction and redirects to the book list. Books with loan history are
 * rejected by the service with HTTP 409.
 */
public class BookDeleteServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "books/delete.jsp";

    private final BookService bookService;

    public BookDeleteServlet() {
        this(new BookServiceImpl());
    }

    public BookDeleteServlet(BookService bookService) {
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
            request.setAttribute("book", bookService.getBookById(bookId));
            request.setAttribute("copyCount", bookService.getCopies(bookId).size());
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
        Integer bookId = RequestParams.positiveId(request, "bookId");
        if (bookId == null) {
            handleNotFound(request, response, new NotFoundException("Book was not found."));
            return;
        }
        try {
            bookService.deleteBook(bookId);
            Flash.success(request, "Book deleted successfully.");
            redirect(request, response, "/books");
        } catch (NotFoundException e) {
            handleNotFound(request, response, e);
        } catch (BusinessRuleException e) {
            handleBusinessRule(request, response, e);
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
        }
    }
}
