<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Access denied" />
    <c:param name="currentPage" value="errors" />
</c:import>

<div class="error-card">
    <svg class="error-illustration error-illustration-danger" width="96" height="96" aria-hidden="true" focusable="false"><use href="#icon-shield-x"/></svg>
    <h1 class="page-title">403 &mdash; Access denied</h1>
    <p class="page-subtitle">The request was blocked because it did not include a valid security token. Reload the page and try again.</p>

    <div class="actions">
        <a href="<c:url value='/dashboard' />" class="btn btn-primary">
            <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-arrow-left"/></svg>
            Back to dashboard
        </a>
    </div>
</div>

<c:import url="/WEB-INF/views/common/foot.jsp" />
