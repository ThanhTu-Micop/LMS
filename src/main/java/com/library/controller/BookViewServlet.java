package com.library.controller;

import com.library.exception.DataAccessException;
import com.library.exception.NotFoundException;
import com.library.service.BookService;
import com.library.service.impl.BookServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Controller for {@code GET /books/view?id=}. Loads the book, its linked authors, and its
 * copies for the detail page.
 */
public class BookViewServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "books/view.jsp";

    private final BookService bookService;

    public BookViewServlet() {
        this(new BookServiceImpl());
    }

    public BookViewServlet(BookService bookService) {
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
            request.setAttribute("copies", bookService.getCopies(bookId));
        } catch (NotFoundException e) {
            handleNotFound(request, response, e);
            return;
        } catch (DataAccessException e) {
            handleUnexpected(request, response, e);
            return;
        }
        forward(request, response, VIEW);
    }
}
