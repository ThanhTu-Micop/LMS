<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<fmt:setLocale value="en" />

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Overdue books" />
    <c:param name="currentPage" value="loans-overdue" />
</c:import>

<h1 class="page-title">Overdue books</h1>
<p class="page-subtitle mt-2">Active loans whose due date has already passed.</p>

<div class="table-wrap">
    <table class="data-table">
        <caption class="visually-hidden">Overdue loans with book, copy, member, dates, and days overdue</caption>
        <thead>
            <tr>
                <th class="col-id">Loan ID</th>
                <th>Book</th>
                <th>Copy</th>
                <th>Member</th>
                <th>Loan date</th>
                <th>Due date</th>
                <th>Days overdue</th>
            </tr>
        </thead>
        <tbody>
            <c:if test="${empty overduePage.content}">
                <tr>
                    <td colspan="7" class="empty-state">
                        <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-check-circle"/></svg>
                        <p>There are no overdue books.</p>
                    </td>
                </tr>
            </c:if>
            <c:forEach var="l" items="${overduePage.content}">
                <tr class="${l.daysOverdue gt 7 ? 'row-critical' : (l.daysOverdue gt 0 ? 'row-warning' : '')}">
                    <td class="col-id mono"><c:out value="${l.loanId}" /></td>
                    <td class="cell-title"><c:out value="${l.bookTitle}" default="Unknown" /></td>
                    <td class="mono"><c:out value="${l.copyCode}" default="Unknown" /></td>
                    <td><c:out value="${l.memberName}" default="Unknown" /></td>
                    <td><fmt:formatNumber value="${l.loanDate.dayOfMonth}" pattern="00" />/<fmt:formatNumber value="${l.loanDate.monthValue}" pattern="00" />/<c:out value="${l.loanDate.year}" /></td>
                    <td><fmt:formatNumber value="${l.dueDate.dayOfMonth}" pattern="00" />/<fmt:formatNumber value="${l.dueDate.monthValue}" pattern="00" />/<c:out value="${l.dueDate.year}" /></td>
                    <td class="text-danger"><strong><c:out value="${l.daysOverdue}" /></strong> days</td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
</div>

<ui:pagination pageData="${overduePage}" baseUrl="/loans/overdue" />

<div class="mt-2">
    <a href="<c:url value='/loans/return' />" class="btn btn-primary">
        <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-check-circle"/></svg>
        Return a book
    </a>
    <a href="<c:url value='/dashboard' />" class="btn btn-secondary">
        <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-arrow-left"/></svg>
        Back to dashboard
    </a>
</div>

<c:import url="/WEB-INF/views/common/foot.jsp" />
