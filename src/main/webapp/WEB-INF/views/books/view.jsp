<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<c:url var="booksUrl" value="/books" />
<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Book details" />
    <c:param name="currentPage" value="books" />
    <c:param name="breadcrumb" value='<a href="${booksUrl}">Books</a> <span class="sep">&rsaquo;</span> <span>Book details</span>' />
</c:import>

<h1 class="page-title">Book details</h1>
<p class="page-subtitle mt-2">Book metadata, authors, and physical copies.</p>

<c:choose>
    <c:when test="${empty book}">
        <div class="empty-state">
            <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-book-open"/></svg>
            <p>The book was not found.</p>
            <a href="<c:url value='/books' />" class="btn btn-primary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-arrow-left"/></svg>
                Back to the book list
            </a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="detail-card">
            <dl class="detail-grid">
                <div class="detail-item">
                    <dt>Book ID</dt>
                    <dd class="mono"><c:out value="${book.bookId}" /></dd>
                </div>
                <div class="detail-item">
                    <dt>ISBN</dt>
                    <dd class="mono"><c:out value="${book.isbn}" /></dd>
                </div>
                <div class="detail-item full">
                    <dt>Title</dt>
                    <dd class="cell-title"><c:out value="${book.title}" /></dd>
                </div>
                <div class="detail-item">
                    <dt>Publisher</dt>
                    <dd><c:out value="${book.publisherName}" default="Unknown" /></dd>
                </div>
                <div class="detail-item">
                    <dt>Category</dt>
                    <dd><c:out value="${book.categoryName}" default="Unknown" /></dd>
                </div>
                <div class="detail-item">
                    <dt>Publication year</dt>
                    <dd><c:out value="${book.publicationYear}" default="Unknown" /></dd>
                </div>
                <div class="detail-item">
                    <dt>Available copies</dt>
                    <dd><c:out value="${book.availableCopies}" default="0" /></dd>
                </div>
                <div class="detail-item full">
                    <dt>Authors</dt>
                    <dd>
                        <c:forEach var="a" items="${book.authors}" varStatus="status">
                            <c:out value="${a.name}" /><c:if test="${not status.last}">, </c:if>
                        </c:forEach>
                        <c:if test="${empty book.authors}">No authors assigned</c:if>
                    </dd>
                </div>
            </dl>
        </div>

        <h2 class="page-title mt-2">Book copies</h2>
        <div class="table-wrap mt-2">
            <table>
                <caption class="visually-hidden">Physical copies of this book and their status</caption>
                <thead>
                    <tr>
                        <th>Copy code</th>
                        <th>Status</th>
                    </tr>
                </thead>
                <tbody>
                    <c:if test="${empty copies}">
                        <tr>
                            <td colspan="2" class="empty-state">
                                <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-layers"/></svg>
                                <p>This book has no copies.</p>
                            </td>
                        </tr>
                    </c:if>
                    <c:forEach var="cp" items="${copies}">
                        <tr>
                            <td class="mono"><c:out value="${cp.copyCode}" /></td>
                            <td><span class="status-badge status-${fn:toLowerCase(cp.status)}"><c:out value="${cp.status}" /></span></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>

        <div class="mt-2">
            <a href="<c:url value='/books/edit' />?id=<c:out value='${book.bookId}' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-pencil"/></svg>
                Edit book
            </a>
            <a href="<c:url value='/books/delete' />?id=<c:out value='${book.bookId}' />" class="btn btn-danger"
               data-confirm="Delete this book? Books with loan history cannot be deleted.">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-trash"/></svg>
                Delete book
            </a>
            <a href="<c:url value='/books' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-arrow-left"/></svg>
                Back
            </a>
        </div>
    </c:otherwise>
</c:choose>

<c:import url="/WEB-INF/views/common/foot.jsp" />
