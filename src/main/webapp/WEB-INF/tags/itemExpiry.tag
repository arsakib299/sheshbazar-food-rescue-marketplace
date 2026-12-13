<%@ tag description="How long the item itself stays good, apart from how long the deal runs (boxes hold several items, so none)" pageEncoding="UTF-8" %>
<%@ attribute name="l" required="true" type="com.sheshbazar.model.Listing" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<c:if test="${not l.rescueBox and not empty l.batch.expiryAt}">
    <c:set var="text" value="${sb:expiry(now, l.batch.expiryAt, lang)}"/>
    <c:if test="${not empty text}"><div class="small"><span class="text-muted"><fmt:message key="deal.expiry"/></span> <span class="fw-semibold">${text}</span></div></c:if>
</c:if>
