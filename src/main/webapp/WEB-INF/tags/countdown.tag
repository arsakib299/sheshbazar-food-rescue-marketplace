<%@ tag description="Live countdown chip (server-rendered, updated by app.js)" pageEncoding="UTF-8" %>
<%@ attribute name="end" required="true" type="java.time.Instant" %>
<%@ attribute name="disables" required="false" description="id of a button to disable when time runs out" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<span class="countdown tone-${sb:urgency(now, end)}" data-countdown-end="${sb:millis(end)}"
      <c:if test="${not empty disables}">data-disables="${disables}"</c:if>
      title="<fmt:message key='countdown.title'/> ${sb:fullDateTime(end)}">
    <i class="bi bi-hourglass-split" aria-hidden="true"></i>
    <span class="visually-hidden"><fmt:message key="countdown.left"/></span>
    <span class="countdown-text">${sb:until(now, end)}</span>
</span>
