<%@ tag description="Demo shop marker: a badge, or with notice=true a short explanation that no real food is handed over" pageEncoding="UTF-8" %>
<%@ attribute name="shop" required="true" type="com.sheshbazar.model.Shop" %>
<%@ attribute name="notice" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:if test="${shop.demo}">
    <c:choose>
        <c:when test="${notice}">
            <div class="alert alert-warning d-flex gap-2 align-items-start" role="note"><i class="bi bi-cone-striped" aria-hidden="true"></i>
                <span><fmt:message key="demo.notice"/></span></div>
        </c:when>
        <c:otherwise><span class="sb-badge tone-warning demo-badge" title="<fmt:message key='demo.badgeTitle'/>"><i class="bi bi-cone-striped" aria-hidden="true"></i><fmt:message key="demo.badge"/></span></c:otherwise>
    </c:choose>
</c:if>
