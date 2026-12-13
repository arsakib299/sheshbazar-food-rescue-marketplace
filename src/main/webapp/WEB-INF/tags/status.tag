<%@ tag description="Coloured status badge for any status enum" pageEncoding="UTF-8" %>
<%@ attribute name="value" required="true" type="java.lang.Object" %>
<%@ attribute name="prefix" required="true" description="i18n key prefix, e.g. status.order" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="v" value="${value.name()}"/>
<c:choose>
    <c:when test="${v == 'VERIFIED' or v == 'ACTIVE' or v == 'COMPLETED' or v == 'PAID' or v == 'RESOLVED' or v == 'APPROVED' or v == 'COLLECTED' or v == 'DISMISSED'}"><c:set var="tone" value="success"/></c:when>
    <c:when test="${v == 'PENDING' or v == 'HELD' or v == 'PAUSED' or v == 'DUE_AT_PICKUP' or v == 'OPEN' or v == 'OFFERED' or v == 'ESCALATED'}"><c:set var="tone" value="warning"/></c:when>
    <c:when test="${v == 'CONFIRMED' or v == 'ACCEPTED' or v == 'ANSWERED'}"><c:set var="tone" value="info"/></c:when>
    <c:when test="${v == 'REJECTED' or v == 'SUSPENDED' or v == 'NO_SHOW' or v == 'REMOVED' or v == 'MISSED' or v == 'UPHELD'}"><c:set var="tone" value="danger"/></c:when>
    <c:otherwise><c:set var="tone" value="neutral"/></c:otherwise>
</c:choose>
<span class="sb-badge tone-${tone}"><fmt:message key="${prefix}.${v}"/></span>
