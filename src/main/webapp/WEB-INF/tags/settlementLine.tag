<%@ tag description="Who owes whom, worded for the seller or the admin" pageEncoding="UTF-8" %>
<%@ attribute name="s" required="true" type="com.sheshbazar.model.Settlement" %>
<%@ attribute name="viewer" required="true" description="seller or admin" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:choose>
    <c:when test="${s.direction == 'PLATFORM_PAYS_SELLER'}">
        <span class="sb-badge tone-success"><i class="bi bi-arrow-down-left" aria-hidden="true"></i>
            <fmt:message key="settle.${viewer}.platformPays"><fmt:param value="${s.balance}"/></fmt:message></span>
    </c:when>
    <c:when test="${s.direction == 'SELLER_PAYS_PLATFORM'}">
        <span class="sb-badge tone-warning"><i class="bi bi-arrow-up-right" aria-hidden="true"></i>
            <fmt:message key="settle.${viewer}.sellerPays"><fmt:param value="${s.balance}"/></fmt:message></span>
    </c:when>
    <c:otherwise><span class="sb-badge"><fmt:message key="settle.settled"/></span></c:otherwise>
</c:choose>
