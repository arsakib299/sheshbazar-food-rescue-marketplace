<%@ tag description="Public impact counter: items rescued, money saved, shops, CO2e avoided (estimate)" pageEncoding="UTF-8" %>
<%@ attribute name="impact" required="false" type="com.sheshbazar.service.ImpactService.Impact" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:if test="${not empty impact}">
    <section class="impact mt-4" aria-labelledby="impact-h">
        <h2 class="h5 text-center mb-3" id="impact-h"><fmt:message key="impact.heading"/></h2>
        <div class="row g-2 g-md-3 text-center">
            <div class="col-6 col-md-3"><div class="stat-tile"><div class="stat-value">${impact.items}</div><div class="stat-label"><fmt:message key="impact.items"/></div></div></div>
            <div class="col-6 col-md-3"><div class="stat-tile"><div class="stat-value">${impact.saved}</div><div class="stat-label"><fmt:message key="impact.saved"/></div></div></div>
            <div class="col-6 col-md-3"><div class="stat-tile"><div class="stat-value">${impact.shops}</div><div class="stat-label"><fmt:message key="impact.shops"/></div></div></div>
            <div class="col-6 col-md-3"><div class="stat-tile"><div class="stat-value">${impact.kgCo2e} kg</div><div class="stat-label"><fmt:message key="impact.co2"/></div></div></div>
        </div>
        <c:if test="${impact.donated > 0}">
            <p class="small text-center mt-2 mb-0"><fmt:message key="impact.donated"><fmt:param value="${impact.donated}"/></fmt:message></p>
        </c:if>
        <p class="small text-muted text-center mt-2 mb-0"><fmt:message key="impact.note"/></p>
    </section>
</c:if>
