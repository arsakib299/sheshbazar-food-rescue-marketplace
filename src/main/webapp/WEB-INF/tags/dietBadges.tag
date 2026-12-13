<%@ tag description="Dietary badges of a deal: diets in green, contained allergens in amber" pageEncoding="UTF-8" %>
<%@ attribute name="tags" required="true" type="com.sheshbazar.model.DietaryTags" %>
<%@ attribute name="box" required="false" type="java.lang.Boolean" description="rescue box: contents vary, say so" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:if test="${not tags.isEmpty()}">
    <ul class="diet-badges list-unstyled">
        <c:forEach items="${tags.badges}" var="t">
            <c:choose>
                <c:when test="${t.allergen}">
                    <li class="sb-badge tone-warning"><i class="bi ${t.icon}" aria-hidden="true"></i> <fmt:message key="diet.has"><fmt:param><fmt:message key="${t.key}"/></fmt:param></fmt:message></li>
                </c:when>
                <c:otherwise>
                    <li class="sb-badge tone-success"><i class="bi ${t.icon}" aria-hidden="true"></i> <fmt:message key="${t.key}"/></li>
                </c:otherwise>
            </c:choose>
        </c:forEach>
        <c:forEach items="${tags.own}" var="o">
            <li class="sb-badge tone-warning"><i class="bi bi-exclamation-triangle" aria-hidden="true"></i> <fmt:message key="diet.has"><fmt:param value="${fn:escapeXml(o)}"/></fmt:message></li>
        </c:forEach>
        <c:if test="${box}"><li class="small text-muted"><fmt:message key="diet.boxVaries"/></li></c:if>
    </ul>
</c:if>
