<%@ tag description="Month selector for statements (GET form, works without JavaScript)" pageEncoding="UTF-8" %>
<%@ attribute name="action" required="true" description="relative URL of the page" %>
<%@ attribute name="months" required="true" type="java.util.List" %>
<%@ attribute name="selected" required="true" type="java.time.YearMonth" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<form method="get" action="${pageContext.request.contextPath}${action}" class="d-flex gap-2 align-items-center flex-wrap">
    <label class="form-label mb-0 small fw-semibold" for="f-month"><fmt:message key="revenue.month"/></label>
    <select class="form-select form-select-sm w-auto" id="f-month" name="month">
        <c:forEach items="${months}" var="m">
            <option value="${m}" ${m == selected ? 'selected' : ''}>${sb:month(m, lang)}</option>
        </c:forEach>
    </select>
    <button type="submit" class="btn btn-sm btn-outline-primary"><fmt:message key="revenue.show"/></button>
</form>
