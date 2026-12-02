<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Members" />
    <c:param name="currentPage" value="members" />
</c:import>

<h1 class="page-title">Manage members</h1>
<p class="page-subtitle mt-2">Search, add, and edit library members.</p>

<div class="toolbar mb-2">
    <a href="<c:url value='/members/new' />" class="btn btn-primary">
        <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-plus"/></svg>
        Add member
    </a>
</div>

<div class="table-wrap">
    <form accept-charset="UTF-8" method="get" action="<c:url value='/members' />" style="margin:0;">
        <div class="filter-bar">
            <label class="visually-hidden" for="memberKeyword">Search members</label>
            <input type="text" id="memberKeyword" name="keyword" class="form-control" placeholder="Search by code or full name"
                   value="<c:out value='${criteria.keyword}' default='' />" maxlength="255" autocomplete="off">
            <label class="visually-hidden" for="memberStatus">Status</label>
            <select id="memberStatus" name="status" class="form-select">
                <option value="">All statuses</option>
                <option value="ACTIVE" <c:if test="${criteria.status == 'ACTIVE'}">selected</c:if>>Active</option>
                <option value="INACTIVE" <c:if test="${criteria.status == 'INACTIVE'}">selected</c:if>>Inactive</option>
            </select>
            <button type="submit" class="btn btn-primary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-search"/></svg>
                Search
            </button>
            <a href="<c:url value='/members' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-x"/></svg>
                Clear filters
            </a>
        </div>
    </form>

    <table class="data-table">
        <caption class="visually-hidden">Library members with code, name, email, status, active loans, and actions</caption>
        <thead>
            <tr>
                <th>Member code</th>
                <th>Full name</th>
                <th>Email</th>
                <th>Status</th>
                <th>Active loans</th>
                <th>Actions</th>
            </tr>
        </thead>
        <tbody>
            <c:if test="${empty memberPage.content}">
                <tr>
                    <td colspan="6" class="empty-state">
                        <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-users"/></svg>
                        <p>No matching members were found.</p>
                        <a href="<c:url value='/members/new' />" class="btn btn-sm btn-primary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-plus"/></svg>
                            Add member
                        </a>
                    </td>
                </tr>
            </c:if>
            <c:forEach var="m" items="${memberPage.content}">
                <tr>
                    <td class="mono"><c:out value="${m.memberCode}" /></td>
                    <td class="cell-title"><c:out value="${m.fullName}" /></td>
                    <td><c:out value="${m.email}" default="—" /></td>
                    <td><span class="status-badge status-${fn:toLowerCase(m.status)}"><c:out value="${m.status}" /></span></td>
                    <td><c:out value="${m.activeLoanCount}" /></td>
                    <td class="actions-cell">
                        <a href="<c:url value='/members/edit' />?id=<c:out value='${m.memberId}' />" class="btn btn-sm btn-secondary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-pencil"/></svg>
                            Edit
                        </a>
                        <c:url var="historyUrl" value="/loans/history">
                            <c:param name="memberId" value="${m.memberId}" />
                        </c:url>
                        <a href="${historyUrl}" class="btn btn-sm btn-secondary">
                            <svg class="icon" width="14" height="14" aria-hidden="true" focusable="false"><use href="#icon-history"/></svg>
                            History
                        </a>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
</div>

<ui:pagination pageData="${memberPage}" baseUrl="/members" />

<c:import url="/WEB-INF/views/common/foot.jsp" />
