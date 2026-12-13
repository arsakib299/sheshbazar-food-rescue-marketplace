<%@ tag description="Cooked items: cooking time and storage give the expiry (worked out again on the server, so it also works without JS)" pageEncoding="UTF-8" %>
<%@ attribute name="noErrors" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="kept" value="${noErrors ? '' : requestScope.form.keptAs}"/>
<c:set var="adjust" value="${noErrors ? '' : requestScope.form.keptAdjust}"/>
<c:set var="adjustErr" value="${noErrors ? null : requestScope.errors.keptAdjust}"/>
<c:set var="keptErr" value="${noErrors ? null : requestScope.errors.keptAs}"/>
<div data-cooked data-t-until="<fmt:message key='cooked.until'/>" data-t-left="<fmt:message key='cooked.left'/>"
     data-t-late="<fmt:message key='cooked.late'/>" data-t-future="<fmt:message key='cooked.future'/>" data-t-hours="<fmt:message key='cooked.hoursRange'/>"
     data-t-time="<fmt:message key='common.time'/>" data-t-choose="<fmt:message key='common.choose'/>">
    <t:field name="cookedAt" label="cooked.when" type="datetime-local" required="true" noErrors="${noErrors}"
             value="${not empty requestScope.form.cookedAt and not noErrors ? requestScope.form.cookedAt : requestScope.cookedNow}"/>
    <fieldset class="mb-3" <c:if test="${not empty keptErr}">aria-describedby="e-keptAs"</c:if>>
        <legend class="form-label fs-6"><fmt:message key="cooked.how"/> <span class="text-danger" aria-hidden="true">*</span></legend>
        <c:forEach var="s" items="ROOM,FRIED,FRIDGE,EXACT">
            <div class="form-check mb-2">
                <input class="form-check-input ${not empty keptErr ? 'is-invalid' : ''}" type="radio" name="keptAs" id="kept-${s}" value="${s}" ${kept == s ? 'checked' : ''}>
                <label class="form-check-label" for="kept-${s}"><fmt:message key="cooked.${s}"/>
                    <span class="d-block small text-muted"><fmt:message key="cooked.${s}.note"/></span></label>
            </div>
        </c:forEach>
        <c:if test="${not empty keptErr}"><div class="invalid-feedback d-block" id="e-keptAs"><fmt:message key="${keptErr}"/></div></c:if>
        <div class="mb-2" data-cooked-adjust>
            <label class="form-label" for="f-keptAdjust"><fmt:message key="cooked.adjust"/></label>
            <select class="form-select ${not empty adjustErr ? 'is-invalid' : ''}" name="keptAdjust" id="f-keptAdjust" aria-describedby="h-keptAdjust">
                <c:forEach var="m" items="-120,-60,0,60,120">
                    <option value="${m}" ${(empty adjust ? '0' : adjust) == m ? 'selected' : ''}><fmt:message key="cooked.adjust.${m}"/></option>
                </c:forEach>
            </select>
            <c:if test="${not empty adjustErr}"><div class="invalid-feedback"><fmt:message key="${adjustErr}"/></div></c:if>
            <div class="form-text" id="h-keptAdjust"><fmt:message key="cooked.adjust.hint"/></div>
        </div>
        <div data-cooked-hours><t:field name="keptHours" label="cooked.hours" type="number" min="2" max="72" step="1" inputmode="numeric" required="true" noErrors="${noErrors}" cssClass="mb-2"/></div>
        <p class="mb-0 fw-semibold" data-cooked-result role="status" aria-live="polite"></p>
    </fieldset>
</div>
