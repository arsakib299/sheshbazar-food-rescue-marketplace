<%@ tag description="Friendly empty state with an optional next action" pageEncoding="UTF-8" %>
<%@ attribute name="icon" required="true" %>
<%@ attribute name="title" required="true" description="i18n key" %>
<%@ attribute name="text" required="false" description="i18n key" %>
<%@ attribute name="href" required="false" %>
<%@ attribute name="action" required="false" description="i18n key of the button" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<div class="sb-empty">
    <i class="bi bi-${icon}" aria-hidden="true"></i>
    <h3><fmt:message key="${title}"/></h3>
    <c:if test="${not empty text}"><p><fmt:message key="${text}"/></p></c:if>
    <c:if test="${not empty href}"><a class="btn btn-primary" href="${pageContext.request.contextPath}${href}"><fmt:message key="${action}"/></a></c:if>
</div>
