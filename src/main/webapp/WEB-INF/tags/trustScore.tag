<%@ tag description="A shop's trust score; with details=true also how it is made up" pageEncoding="UTF-8" %>
<%@ attribute name="trust" required="true" type="com.sheshbazar.model.TrustScore" %>
<%@ attribute name="details" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:choose>
    <c:when test="${not details}">
        <c:if test="${trust.known}"><span class="sb-badge trust-${trust.level}"><i class="bi bi-shield-check" aria-hidden="true"></i><fmt:message key="trust.badge"><fmt:param value="${trust.score}"/></fmt:message></span></c:if>
    </c:when>
    <c:when test="${not trust.known}">
        <p class="small text-muted mb-0"><fmt:message key="trust.unknown"><fmt:param value="${trust.minOrders}"/></fmt:message></p>
    </c:when>
    <c:otherwise>
        <div class="trust">
            <div class="trust-number trust-${trust.level}"><strong>${trust.score}</strong><span>/100</span></div>
            <div class="flex-grow-1 min-w-0">
                <p class="fw-semibold mb-2"><fmt:message key="trust.level.${trust.level}"/></p>
                <div class="trust-row"><span><fmt:message key="trust.ratings"/></span><svg class="trust-bar" aria-hidden="true"><rect width="100%" height="100%"/><rect class="fill" width="${trust.ratingPart}%" height="100%"/></svg><span>${trust.ratingPart}</span></div>
                <div class="trust-row"><span><fmt:message key="trust.problems"/></span><svg class="trust-bar" aria-hidden="true"><rect width="100%" height="100%"/><rect class="fill" width="${trust.problemPart}%" height="100%"/></svg><span>${trust.problemPart}</span></div>
                <p class="small text-muted mb-0 mt-2"><fmt:message key="trust.basis"><fmt:param value="${trust.completedOrders}"/><fmt:param value="${trust.ratingCount}"/><fmt:param value="${trust.solvedProblems}"/><fmt:param value="${trust.unsolvedProblems}"/></fmt:message></p>
            </div>
        </div>
    </c:otherwise>
</c:choose>
