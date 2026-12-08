<%@ tag description="One value of a change request in readable form (category names, taka prices, a dash when empty)" pageEncoding="UTF-8" %>
<%@ attribute name="field" required="true" %>
<%@ attribute name="value" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:choose>
    <c:when test="${empty value}"><span class="text-muted">—</span></c:when>
    <c:when test="${field == 'category'}"><fmt:message key="category.${value}"/></c:when>
    <c:when test="${field == 'foodType'}"><fmt:message key="foodType.${value}"/></c:when>
    <c:when test="${field == 'shopCategory'}"><fmt:message key="shopCategory.${value}"/></c:when>
    <c:when test="${field == 'zoneId'}"><c:set var="zone" value="${requestScope.zoneById[value]}"/><c:out value="${empty zone ? value : zone.displayName(lang)}"/></c:when>
    <c:when test="${field == 'originalPrice' or field == 'floorPrice'}">৳<c:out value="${value}"/></c:when>
    <c:otherwise><c:out value="${value}"/></c:otherwise>
</c:choose>
