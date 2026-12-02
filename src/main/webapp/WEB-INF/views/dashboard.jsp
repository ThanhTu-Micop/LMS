<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Dashboard" />
    <c:param name="currentPage" value="dashboard" />
</c:import>

<div class="page-head">
    <div>
        <h1 class="page-title">Dashboard</h1>
        <p class="page-subtitle">Library activity at a glance.</p>
    </div>
</div>

<c:choose>
    <c:when test="${empty dashboardStats}">
        <div class="empty-state">
            <svg class="empty-icon" width="48" height="48" aria-hidden="true" focusable="false"><use href="#icon-grid"/></svg>
            <p>No dashboard data is available.</p>
        </div>
    </c:when>
    <c:otherwise>
        <div class="kpi-grid">
            <div class="kpi-card kpi-blue">
                <div class="kpi-icon">
                    <svg class="icon" width="24" height="24" aria-hidden="true" focusable="false"><use href="#icon-book-open"/></svg>
                </div>
                <div class="kpi-body">
                    <div class="kpi-value"><c:out value="${dashboardStats.totalBooks}" /></div>
                    <div class="kpi-label">Total books</div>
                </div>
            </div>

            <div class="kpi-card kpi-blue">
                <div class="kpi-icon">
                    <svg class="icon" width="24" height="24" aria-hidden="true" focusable="false"><use href="#icon-users"/></svg>
                </div>
                <div class="kpi-body">
                    <div class="kpi-value"><c:out value="${dashboardStats.totalMembers}" /></div>
                    <div class="kpi-label">Total members</div>
                </div>
            </div>

            <div class="kpi-card kpi-blue">
                <div class="kpi-icon">
                    <svg class="icon" width="24" height="24" aria-hidden="true" focusable="false"><use href="#icon-layers"/></svg>
                </div>
                <div class="kpi-body">
                    <div class="kpi-value"><c:out value="${dashboardStats.totalCopies}" /></div>
                    <div class="kpi-label">Total copies</div>
                </div>
            </div>

            <div class="kpi-card kpi-warning">
                <div class="kpi-icon">
                    <svg class="icon" width="24" height="24" aria-hidden="true" focusable="false"><use href="#icon-bookmark"/></svg>
                </div>
                <div class="kpi-body">
                    <div class="kpi-value"><c:out value="${dashboardStats.activeLoans}" /></div>
                    <div class="kpi-label">Active loans</div>
                </div>
            </div>

            <div class="kpi-card ${dashboardStats.overdueLoans gt 0 ? 'kpi-danger' : 'kpi-warning'}">
                <div class="kpi-icon">
                    <svg class="icon" width="24" height="24" aria-hidden="true" focusable="false"><use href="#icon-alert-triangle"/></svg>
                </div>
                <div class="kpi-body">
                    <div class="kpi-value"><c:out value="${dashboardStats.overdueLoans}" /></div>
                    <div class="kpi-label">Overdue loans</div>
                </div>
            </div>

            <div class="kpi-card kpi-success">
                <div class="kpi-icon">
                    <svg class="icon" width="24" height="24" aria-hidden="true" focusable="false"><use href="#icon-check-circle"/></svg>
                </div>
                <div class="kpi-body">
                    <div class="kpi-value"><c:out value="${dashboardStats.availableCopies}" /></div>
                    <div class="kpi-label">Available copies</div>
                </div>
            </div>
        </div>

        <div class="quick-actions">
            <a href="<c:url value='/loans/borrow' />" class="btn btn-primary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-book"/></svg>
                Borrow a book
            </a>
            <a href="<c:url value='/books/new' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-plus"/></svg>
                Add book
            </a>
        </div>
    </c:otherwise>
</c:choose>

<c:import url="/WEB-INF/views/common/foot.jsp" />
