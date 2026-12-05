<%@ tag description="Heart button to save a shop: a form for customers, a log-in link for guests, nothing for sellers and admins" pageEncoding="UTF-8" %>
<%@ attribute name="shopId" required="true" type="java.lang.Long" %>
<%@ attribute name="saved" required="true" type="java.lang.Boolean" %>
<%@ attribute name="back" required="true" description="relative URL to return to" %>
<%@ attribute name="small" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="size" value="${small ? 'btn-sm' : ''}"/>
<c:choose>
    <c:when test="${empty me}">
        <a class="btn ${size} btn-outline-danger fav-btn" href="${ctx}/login?next=${back}">
            <i class="bi bi-heart" aria-hidden="true"></i> <fmt:message key="favourites.save"/></a>
    </c:when>
    <c:when test="${me.customer}">
        <form method="post" action="${ctx}/customer/favourites" class="d-inline">
            <t:csrf/>
            <input type="hidden" name="shopId" value="${shopId}">
            <input type="hidden" name="back" value="<c:out value='${back}'/>">
            <button type="submit" class="btn ${size} ${saved ? 'btn-danger' : 'btn-outline-danger'} fav-btn" aria-pressed="${saved}">
                <i class="bi ${saved ? 'bi-heart-fill' : 'bi-heart'}" aria-hidden="true"></i>
                <fmt:message key="${saved ? 'favourites.savedButton' : 'favourites.save'}"/></button>
        </form>
    </c:when>
</c:choose>
