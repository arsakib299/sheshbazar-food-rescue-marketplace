<%@ tag description="Dietary tag checkboxes for seller forms (name=diet); allergens include an explicit 'none of these'" pageEncoding="UTF-8" %>
<%@ attribute name="selected" required="false" description="comma-separated tag names already chosen" %>
<%@ attribute name="idSuffix" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="chosen" value="${',' += (empty selected ? '' : selected) += ','}"/>
<c:set var="err" value="${requestScope.errors['diet']}"/>
<fieldset class="mb-3 diet-picker" aria-describedby="diet-hint${idSuffix}${not empty err ? ' diet-err' += idSuffix : ''}">
    <legend class="form-label fs-6 mb-1"><fmt:message key="diet.legend"/> <span class="text-muted small fw-normal">(<fmt:message key="common.optional"/>)</span></legend>
    <div class="small text-muted mb-2" id="diet-hint${idSuffix}"><fmt:message key="diet.hint"/></div>
    <div class="d-flex flex-wrap gap-3 mb-2">
        <c:forEach items="${['VEGETARIAN','VEGAN','HALAL']}" var="t">
            <div class="form-check">
                <input class="form-check-input" type="checkbox" name="diet" value="${t}" id="diet-${t}${idSuffix}" ${fn:contains(chosen, ',' += t += ',') ? 'checked' : ''}>
                <label class="form-check-label" for="diet-${t}${idSuffix}"><fmt:message key="diet.${t}"/></label>
            </div>
        </c:forEach>
    </div>
    <div class="small fw-semibold mb-1"><fmt:message key="diet.contains"/></div>
    <div class="d-flex flex-wrap gap-3">
        <c:forEach items="${['NUTS','MILK','EGG','GLUTEN','FISH','SOY','NO_ALLERGENS']}" var="t">
            <div class="form-check">
                <input class="form-check-input" type="checkbox" name="diet" value="${t}" id="diet-${t}${idSuffix}" ${fn:contains(chosen, ',' += t += ',') ? 'checked' : ''}>
                <label class="form-check-label" for="diet-${t}${idSuffix}"><fmt:message key="diet.${t}"/></label>
            </div>
        </c:forEach>
    </div>
    <c:if test="${not empty err}"><div class="invalid-feedback d-block" id="diet-err${idSuffix}"><fmt:message key="${err}"/></div></c:if>
</fieldset>
