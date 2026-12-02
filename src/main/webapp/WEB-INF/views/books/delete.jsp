<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:url var="booksUrl" value="/books" />
<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Delete book" />
    <c:param name="currentPage" value="books" />
    <c:param name="breadcrumb" value='<a href="${booksUrl}">Books</a> <span class="sep">&rsaquo;</span> <span>Delete book</span>' />
</c:import>

<h1 class="page-title">Delete book</h1>
<p class="page-subtitle mt-2">Confirm the deletion of this book and its copies.</p>

<div class="form-card" style="max-width:520px;">
    <div class="danger-callout" role="alert">
        <svg class="icon" width="18" height="18" aria-hidden="true" focusable="false"><use href="#icon-alert-triangle"/></svg>
        <span><strong>Warning:</strong> This action cannot be undone. A book with any loan history cannot be deleted.
        Otherwise the book, its copies, and its author links are removed.</span>
    </div>

    <div class="form-group">
        <label class="form-label">Book</label>
        <p class="form-control"><c:out value="${book.title}" /></p>
    </div>
    <div class="form-group">
        <label class="form-label">ISBN</label>
        <p class="form-control mono"><c:out value="${book.isbn}" /></p>
    </div>
    <div class="form-group">
        <label class="form-label">Copies to delete</label>
        <p class="form-control"><c:out value="${copyCount}" default="0" /></p>
    </div>

    <form accept-charset="UTF-8" method="post" action="<c:url value='/books/delete' />" data-guard>
        <input type="hidden" name="bookId" value="<c:out value='${book.bookId}' />" />
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}' />" />
        <div class="form-actions">
            <button type="submit" class="btn btn-danger">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-trash"/></svg>
                Delete book
            </button>
            <a href="<c:url value='/books/view' />?id=<c:out value='${book.bookId}' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-x"/></svg>
                Cancel
            </a>
        </div>
    </form>
</div>

<c:import url="/WEB-INF/views/common/foot.jsp" />
