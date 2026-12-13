<%@ tag description="How long the item itself stays good, apart from how long the deal runs (boxes hold several items, so none)" pageEncoding="UTF-8" %>
<%@ attribute name="l" required="true" type="com.sheshbazar.model.Listing" %>
<%@ attribute name="seconds" required="false" type="java.lang.Boolean" description="count down to the second" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<c:if test="${not l.rescueBox and not empty l.batch.expiryAt}">
    <c:set var="left" value="${sb:left(now, l.batch.expiryAt, lang)}"/>
    <c:if test="${not empty left}">
        <c:set var="far" value="${sb:far(now, l.batch.expiryAt)}"/>
        <c:choose>
            <c:when test="${far and seconds}">
                <div><span class="text-muted"><fmt:message key="deal.expiry"/></span> <span class="fw-semibold">${sb:day(l.batch.expiryAt, lang)}</span></div>
                <div class="running fw-semibold text-brand" data-left-until="${sb:millis(l.batch.expiryAt)}" data-seconds>${left}</div>
            </c:when>
            <c:otherwise>
                <div class="${seconds ? '' : 'small'}"><span class="text-muted"><fmt:message key="deal.expiry"/></span> <span class="fw-semibold"><c:if test="${far}">${sb:day(l.batch.expiryAt, lang)} (</c:if><span class="running" data-left-until="${sb:millis(l.batch.expiryAt)}" <c:if test="${seconds}">data-seconds</c:if>>${left}</span><c:if test="${far}">)</c:if></span></div>
            </c:otherwise>
        </c:choose>
    </c:if>
</c:if>
