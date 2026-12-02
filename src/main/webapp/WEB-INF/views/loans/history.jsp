<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<fmt:setLocale value="en" />

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Loan history" />
    <c:param name="currentPage" value="loans-history" />
</c:import>

<h1 class="page-title">Loan history</h1>
<p class="page-subtitle mt-2">View every loan, including returned and overdue items.</p>

<div class="toolbar mb-2">
    <a href="<c:url value='/loans/borrow' />" class="btn btn-primary">
        <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-plus"/></svg>
        New loan
    </a>
</div>

<div class="table-wrap">
    <form accept-charset="UTF-8" method="get" action="<c:url value='/loans/history' />" style="margin:0;">
        <div class="filter-bar">
            <label class="visually-hidden" for="historyMember">Member</label>
            <select id="historyMember" name="memberId" class="form-select">
                <option value="">All members</option>
                <c:forEach var="m" items="${activeMembers}">
                    <option value="${m.memberId}" <c:if test="${m.memberId == criteria.memberId}">selected</c:if>><c:out value="${m.memberCode}" /> &mdash; <c:out value="${m.fullName}" /></option>
                </c:forEach>
            </select>
            <label class="visually-hidden" for="historyStatus">Status</label>
            <select id="historyStatus" name="status" class="form-select">
                <option value="">All statuses</option>
                <option value="ACTIVE" <c:if test="${criteria.status == 'ACTIVE'}">selected</c:if>>Active</option>
                <option value="RETURNED" <c:if test="${criteria.status == 'RETURNED'}">selected</c:if>>Returned</option>
            </select>
            <label class="visually-hidden" for="historyFrom">From date</label>
            <input type="date" id="historyFrom" name="fromDate" class="form-control" aria-label="From date" value="<c:out value='${criteria.fromDate}' default='' />">
            <label class="visually-hidden" for="historyTo">To date</label>
            <input type="date" id="historyTo" name="toDate" class="form-control" aria-label="To date" value="<c:out value='${criteria.toDate}' default='' />">
            <button type="submit" class="btn btn-primary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-filter"/></svg>
                Filter
            </button>
            <a href="<c:url value='/loans/history' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-x"/></svg>
                Clear filters
            </a>
        </div>
    </form>

    <table class="data-table">
        <caption class="visually-hidden">Loan history with book, copy, member, dates, and status</caption>
        <thead>
            <tr>
                <th class="col-id">Loan ID</th>
                <th>Book</th>
                <th>Copy</th>
                <th>Member</th>
                <th>Loan date</th>
                <th>Due date</th>
                <th>Return date</th>
                <th>Status</th>
            </tr>
        </thead>
        <tbody>
            <c:if test="${empty loanPage.content}">
                <tr>
                    <td colspan="8" class="empty-state">
                        <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-history"/></svg>
                        <p>No loans match the selected filters.</p>
                        <a href="<c:url value='/loans/history' />" class="btn btn-sm btn-secondary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-x"/></svg>
                            Clear filters
                        </a>
                    </td>
                </tr>
            </c:if>
            <c:forEach var="l" items="${loanPage.content}">
                <tr>
                    <td class="col-id mono"><c:out value="${l.loanId}" /></td>
                    <td class="cell-title"><c:out value="${l.bookTitle}" default="Unknown" /></td>
                    <td class="mono"><c:out value="${l.copyCode}" default="Unknown" /></td>
                    <td><c:out value="${l.memberName}" default="Unknown" /></td>
                    <td><fmt:formatNumber value="${l.loanDate.dayOfMonth}" pattern="00" />/<fmt:formatNumber value="${l.loanDate.monthValue}" pattern="00" />/<c:out value="${l.loanDate.year}" /></td>
                    <td><fmt:formatNumber value="${l.dueDate.dayOfMonth}" pattern="00" />/<fmt:formatNumber value="${l.dueDate.monthValue}" pattern="00" />/<c:out value="${l.dueDate.year}" /></td>
                    <td>
                        <c:choose>
                            <c:when test="${not empty l.returnDate}"><fmt:formatNumber value="${l.returnDate.dayOfMonth}" pattern="00" />/<fmt:formatNumber value="${l.returnDate.monthValue}" pattern="00" />/<c:out value="${l.returnDate.year}" /></c:when>
                            <c:otherwise>&mdash;</c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${not empty l.returnDate}">
                                <span class="status-badge status-returned">Returned</span>
                            </c:when>
                            <c:when test="${l.overdue}">
                                <span class="status-badge status-overdue">Overdue (<c:out value="${l.daysOverdue}" /> days)</span>
                            </c:when>
                            <c:otherwise>
                                <span class="status-badge status-active">Active</span>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
</div>

<ui:pagination pageData="${loanPage}" baseUrl="/loans/history" />

<c:import url="/WEB-INF/views/common/foot.jsp" />
