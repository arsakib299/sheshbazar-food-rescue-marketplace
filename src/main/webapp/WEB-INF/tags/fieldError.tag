<%@ tag description="Inline validation message for custom inputs (selects, radios)" pageEncoding="UTF-8" %>
<%@ attribute name="name" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="err" value="${requestScope.errors[name]}"/>
<c:if test="${not empty err}"><div class="invalid-feedback d-block" id="e-${name}"><fmt:message key="${err}"/></div></c:if>
