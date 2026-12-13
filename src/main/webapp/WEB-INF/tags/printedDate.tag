<%@ tag description="Expiry by date (typed as printed on the pack) or by time (hours from now), with a switch; fills the date-and-time field after it (needs JS, hidden without)" pageEncoding="UTF-8" %>
<%@ attribute name="typed" required="false" description="date to show again after a failed save" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<div class="mb-3" data-printed-date="f-expiryAt" hidden data-typed="<c:out value='${typed}'/>" data-t-empty="<fmt:message key='printed.empty'/>" data-t-left="<fmt:message key='printed.left'/>" data-t-month="<fmt:message key='printed.month'/>"
     data-t-past="<fmt:message key='printed.past'/>" data-t-far="<fmt:message key='printed.far'/>" data-t-unclear="<fmt:message key='printed.unclear'/>" data-t-until="<fmt:message key='printed.until'/>" data-t-hours="<fmt:message key='printed.hoursRange'/>">
    <fieldset class="mb-3">
        <legend class="form-label fs-6"><fmt:message key="printed.by"/> <span class="text-danger" aria-hidden="true">*</span></legend>
        <div class="btn-group switch-group">
            <input type="radio" class="btn-check" name="expiryBy" id="by-date" value="DATE" checked autocomplete="off">
            <label class="btn btn-outline-primary" for="by-date"><i class="bi bi-calendar3" aria-hidden="true"></i><fmt:message key="printed.byDate"/></label>
            <input type="radio" class="btn-check" name="expiryBy" id="by-time" value="TIME" autocomplete="off">
            <label class="btn btn-outline-primary" for="by-time"><i class="bi bi-clock" aria-hidden="true"></i><fmt:message key="printed.byTime"/></label>
        </div>
    </fieldset>
    <div data-by="DATE">
        <label class="form-label" for="f-printed"><fmt:message key="printed.label"/></label>
        <div class="input-group date-group">
            <input class="form-control" id="f-printed" autocomplete="off" inputmode="text" maxlength="24" placeholder="<fmt:message key='printed.placeholder'/>" aria-describedby="h-printed r-printed">
            <input type="date" class="date-native" tabindex="-1" aria-hidden="true" data-printed-calendar>
            <button type="button" class="btn date-open" data-printed-open aria-label="<fmt:message key='printed.calendar'/>" title="<fmt:message key='printed.calendar'/>"><i class="bi bi-calendar3" aria-hidden="true"></i></button>
        </div>
        <div class="form-text" id="h-printed"><fmt:message key="printed.hint"/></div>
    </div>
    <div data-by="TIME" hidden>
        <label class="form-label" for="f-hours"><fmt:message key="cooked.hours"/></label>
        <div class="input-group">
            <input class="form-control" id="f-hours" autocomplete="off" inputmode="numeric" maxlength="4" aria-describedby="h-hours r-printed">
            <span class="input-group-text"><fmt:message key="printed.hoursUnit"/></span>
        </div>
        <div class="form-text" id="h-hours"><fmt:message key="printed.hoursHint"/></div>
    </div>
    <p class="mb-1 mt-1 fw-semibold" id="r-printed" role="status" aria-live="polite"></p>
</div>
