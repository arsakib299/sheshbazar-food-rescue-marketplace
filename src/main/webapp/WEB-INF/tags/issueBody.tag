<%@ tag description="What was reported, the shop's answer and the decision" pageEncoding="UTF-8" %>
<%@ attribute name="issue" required="true" type="com.sheshbazar.model.OrderIssue" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<div class="issue-step">
    <div class="small text-muted"><fmt:message key="issue.reported"/> · ${sb:dateTime(issue.createdAt)}</div>
    <strong><fmt:message key="issue.kind.${issue.kind}"/></strong>
    <p class="mb-0 text-break"><c:out value="${issue.details}"/></p>
    <c:if test="${issue.photo}"><a href="${pageContext.request.contextPath}/account/issue-photo?id=${issue.id}" target="_blank" rel="noopener"><img class="issue-photo keep" src="${pageContext.request.contextPath}/account/issue-photo?id=${issue.id}" alt="<fmt:message key='issue.photoAlt'/>"></a></c:if>
</div>
<c:if test="${not empty issue.reply}">
    <div class="issue-step">
        <div class="small text-muted"><fmt:message key="issue.shopAnswer"/> · ${sb:dateTime(issue.repliedAt)}</div>
        <strong><fmt:message key="issue.offer.${issue.offer}"/></strong>
        <p class="mb-0 text-break"><c:out value="${issue.reply}"/></p>
    </div>
</c:if>
<c:if test="${not empty issue.adminNote}">
    <div class="issue-step">
        <div class="small text-muted"><fmt:message key="issue.decision"/> · ${sb:dateTime(issue.closedAt)}</div>
        <p class="mb-0 text-break"><c:out value="${issue.adminNote}"/></p>
    </div>
</c:if>
