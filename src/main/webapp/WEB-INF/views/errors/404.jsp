<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Page not found" />
    <c:param name="currentPage" value="errors" />
</c:import>

<div class="error-card">
    <svg class="error-illustration" width="96" height="96" aria-hidden="true" focusable="false"><use href="#icon-compass"/></svg>
    <h1 class="page-title">404 &mdash; Page not found</h1>
    <p class="page-subtitle">The page you requested does not exist.</p>

    <div class="actions">
        <a href="<c:url value='/dashboard' />" class="btn btn-primary">
            <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-arrow-left"/></svg>
            Back to dashboard
        </a>
    </div>
</div>

<c:import url="/WEB-INF/views/common/foot.jsp" />
