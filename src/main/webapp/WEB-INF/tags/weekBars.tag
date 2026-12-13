<%@ tag description="Weekly bar chart of one series (no legend: the heading names it); hover or focus a bar for its value" pageEncoding="UTF-8" %>
<%@ attribute name="series" required="true" type="com.sheshbazar.service.GrowthService.Series" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<section class="sb-card sb-card-body week-chart" aria-labelledby="chart-${series.key}">
    <div class="d-flex justify-content-between align-items-baseline gap-2">
        <h2 class="h6 mb-0" id="chart-${series.key}"><fmt:message key="growth.series.${series.key}"/></h2>
        <span class="small text-muted"><fmt:message key="growth.total"><fmt:param value="${series.total}"/></fmt:message></span>
    </div>
    <p class="week-chart-now mb-2">
        <strong>${series.thisWeek}</strong> <span class="small text-muted"><fmt:message key="growth.thisWeek"/></span>
        <span class="small text-muted">· <fmt:message key="growth.lastWeek"><fmt:param value="${series.lastWeek}"/></fmt:message></span>
    </p>
    <div class="week-bars" role="list">
        <c:if test="${series.max > 0}"><span class="week-bars-max" aria-hidden="true">${series.max}</span></c:if>
        <c:forEach items="${series.points}" var="p">
            <c:set var="tip"><fmt:message key="growth.weekOf"><fmt:param value="${p.label}"/></fmt:message>: ${p.value}</c:set>
            <div class="week-bar ${p.current ? 'current' : ''}" role="listitem" tabindex="0" data-tip="${tip}" aria-label="${tip}">
                <%-- height as an SVG attribute: the security policy blocks inline styles --%><svg class="week-bar-fill" height="${p.heightPercent}%" aria-hidden="true"></svg>
            </div>
        </c:forEach>
    </div>
    <div class="week-axis" aria-hidden="true">
        <span>${series.points[0].label}</span><span><fmt:message key="growth.now"/></span>
    </div>
</section>
