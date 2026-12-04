<%@ tag description="Home page section: heading, see-all link and a grid of deal cards" pageEncoding="UTF-8" %>
<%@ attribute name="id" required="true" %>
<%@ attribute name="title" required="true" description="i18n key" %>
<%@ attribute name="icon" required="true" %>
<%@ attribute name="items" required="true" type="java.util.List" %>
<%@ attribute name="more" required="false" description="relative URL of the full list" %>
<%@ attribute name="emptyKey" required="false" description="i18n key shown when there are no items" %>
<%@ attribute name="note" required="false" description="already translated line shown under the heading when there are items" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<section aria-labelledby="${id}">
    <div class="sb-section-title">
        <h2 id="${id}"><i class="bi bi-${icon} text-accent" aria-hidden="true"></i> <fmt:message key="${title}"/></h2>
        <c:if test="${not empty more and not empty items}"><a href="${pageContext.request.contextPath}${more}"><fmt:message key="home.seeAll"/> <i class="bi bi-chevron-right" aria-hidden="true"></i></a></c:if>
    </div>
    <c:choose>
        <c:when test="${empty items}">
            <c:if test="${not empty emptyKey}"><p class="text-muted small mb-0"><fmt:message key="${emptyKey}"/></p></c:if>
        </c:when>
        <c:otherwise>
            <c:if test="${not empty note}"><p class="text-muted small mb-2"><c:out value="${note}"/></p></c:if>
            <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
                <c:forEach items="${items}" var="d"><div class="col"><t:dealCard l="${d}"/></div></c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>
