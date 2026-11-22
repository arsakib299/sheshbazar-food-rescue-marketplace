<%@ tag description="One-time flash message" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<c:if test="${not empty flash}">
    <c:set var="icon" value="${flash.type == 'success' ? 'check-circle' : (flash.type == 'danger' ? 'exclamation-octagon' : (flash.type == 'warning' ? 'exclamation-triangle' : 'info-circle'))}"/>
    <div class="alert alert-${flash.type}" role="${flash.type == 'danger' ? 'alert' : 'status'}">
        <i class="bi bi-${icon}" aria-hidden="true"></i>
        <div><fmt:message key="${flash.key}"><c:forEach items="${flash.args}" var="a"><fmt:param value="${sb:arg(a)}"/></c:forEach></fmt:message></div>
    </div>
</c:if>
