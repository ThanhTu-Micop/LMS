<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Request cannot be completed" />
    <c:param name="currentPage" value="errors" />
</c:import>

<div class="error-card">
    <svg class="error-illustration error-illustration-warning" width="96" height="96" aria-hidden="true" focusable="false"><use href="#icon-alert-octagon"/></svg>
    <h1 class="page-title">409 &mdash; Request cannot be completed</h1>
    <p class="page-subtitle">The action conflicts with the current state of the library data. Review the message above and try again.</p>

    <div class="actions">
        <a href="<c:url value='/dashboard' />" class="btn btn-primary">
            <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-arrow-left"/></svg>
            Back to dashboard
        </a>
    </div>
</div>

<c:import url="/WEB-INF/views/common/foot.jsp" />
