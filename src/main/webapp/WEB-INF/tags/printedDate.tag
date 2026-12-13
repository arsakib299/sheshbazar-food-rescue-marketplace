<%@ tag description="Expiry date typed exactly as printed on the pack; fills the date-and-time field after it (needs JS, hidden without)" pageEncoding="UTF-8" %>
<%@ attribute name="typed" required="false" description="date to show again after a failed save" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<div class="mb-3" data-printed-date="f-expiryAt" hidden data-typed="<c:out value='${typed}'/>" data-t-empty="<fmt:message key='printed.empty'/>" data-t-left="<fmt:message key='printed.left'/>" data-t-month="<fmt:message key='printed.month'/>"
     data-t-past="<fmt:message key='printed.past'/>" data-t-far="<fmt:message key='printed.far'/>" data-t-unclear="<fmt:message key='printed.unclear'/>">
    <label class="form-label" for="f-printed"><fmt:message key="printed.label"/> <span class="text-danger" aria-hidden="true">*</span></label>
    <input class="form-control form-control-lg" id="f-printed" autocomplete="off" inputmode="text" maxlength="24" placeholder="25/12/26" aria-describedby="h-printed r-printed">
    <div class="form-text" id="h-printed"><fmt:message key="printed.hint"/></div>
    <p class="mb-1 mt-1 fw-semibold" id="r-printed" role="status" aria-live="polite"></p>
    <button type="button" class="btn btn-link btn-sm p-0" data-printed-exact><fmt:message key="printed.exact"/></button>
</div>
