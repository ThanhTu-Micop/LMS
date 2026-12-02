<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="en" />

<c:import url="/WEB-INF/views/common/head.jsp">
    <c:param name="pageTitle" value="Borrow a book" />
    <c:param name="currentPage" value="loans" />
</c:import>

<h1 class="page-title">Borrow a book</h1>
<p class="page-subtitle mt-2">Select an active member and an available copy. The due date is always 14 calendar days after the loan date.</p>

<div class="form-card">
    <form accept-charset="UTF-8" method="post" action="<c:url value='/loans/borrow' />" data-guard>
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}' />" />

        <div class="form-group">
            <label class="form-label" for="memberId">Member <span class="text-danger">*</span></label>
            <select id="memberId" name="memberId" class="form-select <c:if test='${not empty fieldErrors.memberId}'>error</c:if>" required
                    <c:if test="${not empty fieldErrors.memberId}">aria-invalid="true" aria-describedby="memberId-error"</c:if>>
                <option value="">-- Select an active member --</option>
                <c:forEach var="m" items="${activeMembers}">
                    <option value="${m.memberId}" <c:if test="${m.memberId == param.memberId}">selected</c:if>><c:out value="${m.memberCode}" /> &mdash; <c:out value="${m.fullName}" /></option>
                </c:forEach>
            </select>
            <c:if test="${not empty fieldErrors.memberId}"><p class="field-error" id="memberId-error" role="alert"><c:out value="${fieldErrors.memberId}" /></p></c:if>
        </div>

        <div class="form-group">
            <label class="form-label" for="copyId">Available copy <span class="text-danger">*</span></label>
            <select id="copyId" name="copyId" class="form-select <c:if test='${not empty fieldErrors.copyId}'>error</c:if>" required
                    <c:if test="${not empty fieldErrors.copyId}">aria-invalid="true" aria-describedby="copyId-error"</c:if>>
                <option value="">-- Select an available copy --</option>
                <c:forEach var="cp" items="${availableCopies}">
                    <option value="${cp.copyId}" <c:if test="${cp.copyId == param.copyId}">selected</c:if>><c:out value="${cp.copyCode}" /> &mdash; <c:out value="${cp.bookTitle}" /></option>
                </c:forEach>
            </select>
            <c:if test="${not empty fieldErrors.copyId}"><p class="field-error" id="copyId-error" role="alert"><c:out value="${fieldErrors.copyId}" /></p></c:if>
        </div>

        <div class="form-group">
            <label class="form-label" for="loanDate">Loan date</label>
            <input type="date" id="loanDate" name="loanDate" class="form-control <c:if test='${not empty fieldErrors.loanDate}'>error</c:if>"
                   value="<c:out value='${loanDate}' default='' />"
                   max="<c:out value='${today}' default='' />"
                   <c:if test="${not empty fieldErrors.loanDate}">aria-invalid="true" aria-describedby="loanDate-error"</c:if>>
            <p class="text-muted">The due date is computed automatically as the loan date plus 14 calendar days.</p>
            <c:if test="${not empty fieldErrors.loanDate}"><p class="field-error" id="loanDate-error" role="alert"><c:out value="${fieldErrors.loanDate}" /></p></c:if>
        </div>

        <div class="due-date-callout">
            <svg class="icon" width="20" height="20" aria-hidden="true" focusable="false"><use href="#icon-calendar"/></svg>
            <span>Due date:
                <strong id="dueDateDisplay" data-loan-days="14"><c:choose><c:when test="${not empty dueDate}"><fmt:formatNumber value="${dueDate.dayOfMonth}" pattern="00" />/<fmt:formatNumber value="${dueDate.monthValue}" pattern="00" />/<c:out value="${dueDate.year}" /></c:when><c:otherwise>&mdash;</c:otherwise></c:choose></strong>
            </span>
        </div>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-book"/></svg>
                Borrow book
            </button>
            <a href="<c:url value='/dashboard' />" class="btn btn-secondary">
                <svg class="icon" width="16" height="16" aria-hidden="true" focusable="false"><use href="#icon-x"/></svg>
                Cancel
            </a>
        </div>
    </form>
</div>

<c:import url="/WEB-INF/views/common/foot.jsp" />
