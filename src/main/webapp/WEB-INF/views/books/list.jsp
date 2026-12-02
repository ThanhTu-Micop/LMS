<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Books" />
    <c:param name="currentPage" value="books" />
</c:import>

<h1 class="page-title">Manage books</h1>
<p class="page-subtitle mt-2">Search, view, add, edit, and delete book titles.</p>

<div class="toolbar mb-2">
    <a href="<c:url value='/books/new' />" class="btn btn-primary">
        <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-plus"/></svg>
        Add book
    </a>
</div>

<div class="table-wrap">
    <form accept-charset="UTF-8" method="get" action="<c:url value='/books' />" style="margin:0;">
        <div class="filter-bar">
            <label class="visually-hidden" for="bookKeyword">Search books</label>
            <input type="text" id="bookKeyword" name="keyword" class="form-control" placeholder="Search by ISBN or title"
                   value="<c:out value='${criteria.keyword}' default='' />" maxlength="255" autocomplete="off">
            <label class="visually-hidden" for="bookPublisher">Publisher</label>
            <select id="bookPublisher" name="publisherId" class="form-select">
                <option value="">All publishers</option>
                <c:forEach var="p" items="${publishers}">
                    <option value="${p.publisherId}" <c:if test="${p.publisherId == criteria.publisherId}">selected</c:if>><c:out value="${p.name}" /></option>
                </c:forEach>
            </select>
            <label class="visually-hidden" for="bookCategory">Category</label>
            <select id="bookCategory" name="categoryId" class="form-select">
                <option value="">All categories</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.categoryId}" <c:if test="${cat.categoryId == criteria.categoryId}">selected</c:if>><c:out value="${cat.name}" /></option>
                </c:forEach>
            </select>
            <label class="visually-hidden" for="bookAuthor">Author name</label>
            <input type="text" id="bookAuthor" name="authorName" class="form-control" placeholder="Author name"
                   value="<c:out value='${criteria.authorName}' default='' />" maxlength="255" autocomplete="off">
            <label class="form-checkbox" style="margin:0;">
                <input type="checkbox" name="availableOnly" value="true" <c:if test="${criteria.availableOnly}">checked</c:if>> Available copies only
            </label>
            <button type="submit" class="btn btn-primary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-search"/></svg>
                Search
            </button>
            <a href="<c:url value='/books' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-x"/></svg>
                Clear filters
            </a>
        </div>
    </form>

    <table class="data-table">
        <caption class="visually-hidden">Book titles with ISBN, publisher, category, year, availability, and actions</caption>
        <thead>
            <tr>
                <th class="col-id">ID</th>
                <th>ISBN</th>
                <th>Title</th>
                <th>Publisher</th>
                <th>Category</th>
                <th>Year</th>
                <th>Availability</th>
                <th>Actions</th>
            </tr>
        </thead>
        <tbody>
            <c:if test="${empty bookPage.content}">
                <tr>
                    <td colspan="8" class="empty-state">
                        <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-book-open"/></svg>
                        <p>No matching books were found.</p>
                        <a href="<c:url value='/books/new' />" class="btn btn-sm btn-primary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-plus"/></svg>
                            Add book
                        </a>
                    </td>
                </tr>
            </c:if>
            <c:forEach var="b" items="${bookPage.content}">
                <tr>
                    <td class="col-id"><c:out value="${b.bookId}" /></td>
                    <td class="mono"><c:out value="${b.isbn}" /></td>
                    <td class="cell-title"><c:out value="${b.title}" /></td>
                    <td><c:out value="${b.publisherName}" default="Unknown" /></td>
                    <td><c:out value="${b.categoryName}" default="Unknown" /></td>
                    <td><c:out value="${b.publicationYear}" default="—" /></td>
                    <td>
                        <c:choose>
                            <c:when test="${b.availableCopies gt 0}">
                                <span class="status-badge status-available">Available (<c:out value="${b.availableCopies}" />)</span>
                            </c:when>
                            <c:otherwise>
                                <span class="status-badge status-borrowed">Unavailable</span>
                            </c:otherwise>
                        </c:choose>
                    </td>
                    <td class="actions-cell">
                        <a href="<c:url value='/books/view' />?id=<c:out value='${b.bookId}' />" class="btn btn-sm btn-secondary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-eye"/></svg>
                            View
                        </a>
                        <a href="<c:url value='/books/edit' />?id=<c:out value='${b.bookId}' />" class="btn btn-sm btn-secondary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-pencil"/></svg>
                            Edit
                        </a>
                        <a href="<c:url value='/books/delete' />?id=<c:out value='${b.bookId}' />" class="btn btn-sm btn-danger"
                           data-confirm="Delete this book? Books with loan history cannot be deleted.">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-trash"/></svg>
                            Delete
                        </a>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
</div>

<ui:pagination pageData="${bookPage}" baseUrl="/books" />

<c:import url="/WEB-INF/views/common/foot.jsp" />
