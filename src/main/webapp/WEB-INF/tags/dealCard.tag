<%@ tag description="Marketplace deal card: one clear Reserve action, true remaining time and stock only" pageEncoding="UTF-8" %>
<%@ attribute name="l" required="true" type="com.sheshbazar.model.Listing" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<article class="deal-card">
    <%-- Only a real product photo (seller upload or the demo import) gets a picture. A rescue box has no photo of its
         own (its contents are a surprise), so it gets a drawn box in its category colour instead: CSS only, no
         download. Products without a photo show no picture area; low-data mode loads no photos. --%>
    <c:set var="media" value="${l.hasImage and not lowData}"/>
    <c:set var="boxArt" value="${not media and l.rescueBox and not lowData}"/>
    <c:if test="${media}">
        <div class="deal-media has-photo">
            <img src="${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion}&amp;w=480" srcset="${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion}&amp;w=480 480w, ${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion}&amp;w=800 800w"
                 sizes="(min-width: 992px) 300px, (min-width: 576px) 50vw, 100vw" alt="" loading="lazy" decoding="async">
            <c:if test="${l.discountPercent > 0}">
                <span class="deal-badge"><fmt:message key="deal.off"><fmt:param value="${l.discountPercent}"/></fmt:message></span>
            </c:if>
        </div>
    </c:if>
    <c:if test="${boxArt}">
        <div class="deal-media box-art cat-${l.category}" aria-hidden="true">
            <i class="bi bi-gift-fill placeholder-icon"></i>
            <span class="box-art-label"><fmt:message key="deal.boxArt"/></span>
            <c:if test="${l.discountPercent > 0}">
                <span class="deal-badge"><fmt:message key="deal.off"><fmt:param value="${l.discountPercent}"/></fmt:message></span>
            </c:if>
        </div>
    </c:if>
    <div class="deal-body">
        <c:if test="${not media and not boxArt and l.discountPercent > 0}">
            <span class="deal-badge is-inline"><fmt:message key="deal.off"><fmt:param value="${l.discountPercent}"/></fmt:message></span>
        </c:if>
        <h3 class="deal-title"><a href="${ctx}/listing?id=${l.id}"><c:out value="${l.title}"/></a></h3>
        <div class="deal-shop">
            <i class="bi bi-shop" aria-hidden="true"></i>
            <span><c:out value="${l.shop.name}"/></span>
            <t:demoBadge shop="${l.shop}"/>
            <c:if test="${l.shop.ratingCount > 0}"><span class="deal-rating" title="<fmt:message key='review.count'><fmt:param value='${l.shop.ratingCount}'/></fmt:message>"><i class="bi bi-star-fill" aria-hidden="true"></i> ${l.shop.ratingText}<span class="text-muted"> (${l.shop.ratingCount})</span></span></c:if>
            <c:if test="${l.shop.verified}">
                <i class="bi bi-patch-check-fill verified" aria-hidden="true"></i>
                <span class="visually-hidden"><fmt:message key="shop.verified"/></span>
            </c:if>
            <c:if test="${not empty l.distanceKm}"><span aria-hidden="true">·</span><span>${sb:km(l.distanceKm)}</span></c:if>
        </div>
        <t:dietBadges tags="${l.dietaryTags}"/>
        <div class="d-flex align-items-baseline gap-2 flex-wrap">
            <span class="price-now">${l.payablePrice}</span>
            <c:if test="${l.discountPercent > 0}">
                <span class="price-was"><span class="visually-hidden"><fmt:message key="deal.was"/></span>${l.originalPrice}</span>
            </c:if>
            <c:if test="${l.rescueBox}"><span class="sb-badge tone-accent"><fmt:message key="deal.box"/></span></c:if>
        </div>
        <t:itemExpiry l="${l}"/>
        <div class="deal-meta">
            <t:countdown end="${l.endsAt}" label="deal.endsIn"/>
            <span class="text-muted"><fmt:message key="deal.left"><fmt:param value="${l.stock}"/></fmt:message></span>
        </div>
        <div class="deal-actions">
            <c:choose>
                <%-- Only guests and customers can reserve; the server also rejects cart requests from other roles. --%>
                <c:when test="${empty me or me.customer}">
                    <form method="post" action="${ctx}/cart">
                        <t:csrf/>
                        <input type="hidden" name="action" value="add">
                        <input type="hidden" name="listingId" value="${l.id}">
                        <input type="hidden" name="qty" value="1">
                        <button type="submit" class="btn btn-primary w-100"><i class="bi bi-bag-plus" aria-hidden="true"></i><fmt:message key="deal.reserve"/></button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a class="btn btn-outline-primary w-100" href="${ctx}/listing?id=${l.id}"><i class="bi bi-eye" aria-hidden="true"></i><fmt:message key="deal.view"/></a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</article>
