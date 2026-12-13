<%@ tag description="Live countdown chip (server-rendered, updated by app.js)" pageEncoding="UTF-8" %>
<%@ attribute name="end" required="true" type="java.time.Instant" %>
<%@ attribute name="disables" required="false" description="id of a button to disable when time runs out" %>
<%@ attribute name="noDate" required="false" type="java.lang.Boolean" description="the date is already next to it" %>
<%@ attribute name="label" required="false" description="i18n key shown before the time" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<%-- With more than 10 days left the date says more than the count, so it is shown as well. --%>
<c:set var="far" value="${not noDate and sb:far(now, end)}"/>
<c:if test="${far}"><span class="countdown-far"></c:if><span class="countdown tone-${sb:urgency(now, end)}" data-countdown-end="${sb:millis(end)}"
      <c:if test="${not empty disables}">data-disables="${disables}"</c:if>
      title="<fmt:message key='countdown.title'/> ${sb:fullDateTime(end)}">
    <i class="bi bi-hourglass-split" aria-hidden="true"></i>
    <span class="${empty label ? 'visually-hidden' : 'fw-normal'}"><fmt:message key="${empty label ? 'countdown.left' : label}"/></span>
    <span class="countdown-text">${sb:digits(sb:until(now, end), lang)}</span>
</span><c:if test="${far}"><span class="small text-muted">${sb:fullDateTime(end)}</span></span></c:if>
