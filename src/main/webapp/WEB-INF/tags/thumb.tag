<%@ tag description="Small product photo; renders nothing when the product has no photo or low-data mode is on" pageEncoding="UTF-8" %>
<%@ attribute name="productId" required="true" type="java.lang.Long" %>
<%@ attribute name="version" required="true" type="java.lang.Long" %>
<%@ attribute name="size" required="false" description="sm (40px), md (56px, default) or lg (72px)" %>
<%@ attribute name="alt" required="false" description="empty (decorative) when the product name is shown next to it" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${version > 0 and productId > 0 and not requestScope.lowData}">
    <c:set var="px" value="${size == 'sm' ? 40 : (size == 'lg' ? 72 : 56)}"/>
    <img class="prod-thumb" src="${pageContext.request.contextPath}/media/product?id=${productId}&amp;v=${version}&amp;w=160"
         alt="<c:out value='${alt}'/>" width="${px}" height="${px}" loading="lazy" decoding="async">
</c:if>
