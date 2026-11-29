package com.library.service;

import com.library.model.Author;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Category;
import com.library.model.Page;
import com.library.model.Publisher;
import com.library.model.criteria.BookSearchCriteria;

import java.util.List;

/**
 * Business operations for the book catalog.
 *
 * <p>The service owns transaction boundaries for create, update, and delete. Reads throw
 * {@link com.library.exception.NotFoundException} when a requested book does not exist.
 * A book detail always includes its linked authors, because the view reads
 * {@code book.authors} directly.
 */
public interface BookService {

    /** Returns one page of books matching the supplied filters; never {@code null}. */
    Page<Book> searchBooks(BookSearchCriteria criteria);

    /**
     * Returns a book together with its linked authors.
     *
     * @throws com.library.exception.NotFoundException when the id does not exist
     */
    Book getBookById(int bookId);

    /** Returns every physical copy of a book, ordered by copy code. */
    List<BookCopy> getCopies(int bookId);

    /**
     * Creates a book, links its authors, and creates the requested number of AVAILABLE
     * copies in one transaction.
     *
     * @return the generated book id
     */
    int createBook(Book book, List<Integer> authorIds, int initialCopyCount);

    /**
     * Updates a book and replaces its author links in one transaction.
     *
     * @throws com.library.exception.NotFoundException when the book does not exist
     */
    void updateBook(Book book, List<Integer> authorIds);

    /**
     * Deletes a book, its author links, and its copies in one transaction. A book with any
     * loan history is rejected before SQL runs.
     *
     * @throws com.library.exception.BusinessRuleException when loan history exists
     * @throws com.library.exception.NotFoundException     when the book does not exist
     */
    void deleteBook(int bookId);

    /** Returns the complete publisher list for book forms. */
    List<Publisher> listPublishers();

    /** Returns the complete category list for book forms. */
    List<Category> listCategories();

    /** Returns the complete author list for the multi-select on book forms. */
    List<Author> listAuthors();
}
