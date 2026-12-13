<t:page title="shopPage.title" active="deals">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="s" value="${page.shop}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/deals"><fmt:message key="nav.deals"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${s.name}"/></li>
        </ol>
    </nav>
    <section class="sb-card mt-2 ${s.hasCover ? 'shop-hero' : ''}">
        <c:if test="${s.hasCover}"><div class="shop-cover"><img src="${ctx}/media/shop?id=${s.id}&amp;kind=cover&amp;v=${s.coverVersion}" alt=""></div></c:if>
        <div class="sb-card-body d-flex gap-3 align-items-start ${s.hasCover ? 'shop-hero-body' : ''}">
            <c:choose>
                <c:when test="${s.hasLogo}"><div class="shop-logo ${s.hasCover ? '' : 'shop-logo-inline'}"><img src="${ctx}/media/shop?id=${s.id}&amp;kind=logo&amp;v=${s.logoVersion}" alt="<fmt:message key='shop.logoAlt'><fmt:param value='${fn:escapeXml(s.name)}'/></fmt:message>"><i class="bi bi-shop" aria-hidden="true"></i></div></c:when>
                <c:otherwise><div class="store-icon flex-shrink-0"><i class="bi bi-shop" aria-hidden="true"></i></div></c:otherwise>
            </c:choose>
            <div class="min-w-0">
                <div class="d-flex align-items-center gap-2 flex-wrap mb-1">
                    <h1 class="h2 mb-0"><c:out value="${s.name}"/></h1>
                    <t:favouriteButton shopId="${s.id}" saved="${favourite}" back="/shop?id=${s.id}" small="true"/>
                </div>
                <p class="mb-1"><span class="sb-badge tone-success"><i class="bi bi-patch-check-fill" aria-hidden="true"></i><fmt:message key="shop.verified"/></span>
                    <t:trustScore trust="${trust}"/>
                    <t:demoBadge shop="${s}"/>
                    <span class="small text-muted"><fmt:message key="shopCategory.${s.category}"/></span></p>
                <p class="small text-muted mb-0"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${s.address}"/>, <c:out value="${s.area}"/>
                    · <c:out value="${s.zoneName}"/><c:if test="${not empty page.distanceKm}"> · ${sb:km(page.distanceKm)}</c:if></p>
                <c:if test="${s.hasHours()}">
                    <p class="small mb-0 mt-1">
                        <c:choose>
                            <c:when test="${openNow}"><span class="sb-badge tone-success"><i class="bi bi-door-open" aria-hidden="true"></i><fmt:message key="hours.openNow"/></span></c:when>
                            <c:otherwise><span class="sb-badge tone-danger"><i class="bi bi-door-closed" aria-hidden="true"></i><fmt:message key="hours.closedNow"/></span></c:otherwise>
                        </c:choose>
                        <span class="text-muted ms-1"><i class="bi bi-clock" aria-hidden="true"></i> <fmt:message key="hours.range"><fmt:param value="${sb:clock(s.opensAt)}"/><fmt:param value="${sb:clock(s.closesAt)}"/></fmt:message><c:if test="${s.overnight}"> <fmt:message key="hours.overnight"/></c:if></span>
                    </p>
                </c:if>
            </div>
        </div>
    </section>
    <div class="mt-3">
        <t:demoBadge shop="${s}" notice="true"/>
        <fmt:message key="share.shopText" var="shopShareText"><fmt:param value="${s.name}"/></fmt:message>
        <t:shareButtons link="${requestScope.canonical}" text="${shopShareText}" id="share-shop"/>
    </div>
    <div class="sb-section-title"><h2><fmt:message key="shopPage.deals"/></h2></div>
    <c:choose>
        <c:when test="${empty page.deals}"><t:empty icon="basket" title="shopPage.emptyTitle" text="shopPage.emptyText" href="/deals" action="home.seeAll"/></c:when>
        <c:otherwise>
            <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
                <c:forEach items="${page.deals}" var="d"><div class="col"><t:dealCard l="${d}"/></div></c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
    <section class="sb-card sb-card-body mt-4" id="trust" aria-labelledby="trust-h">
        <h2 class="h5" id="trust-h"><fmt:message key="trust.title"/></h2>
        <t:trustScore trust="${trust}" details="true"/>
    </section>
    <section class="mt-4" aria-labelledby="reviews-h">
        <h2 class="h5" id="reviews-h"><i class="bi bi-star-fill text-warning" aria-hidden="true"></i> <fmt:message key="review.shopHeading"/>
            <c:if test="${s.ratingCount > 0}"><span class="deal-rating ms-1">${s.ratingText}<span class="text-muted"> · <fmt:message key="review.count"><fmt:param value="${s.ratingCount}"/></fmt:message></span></span></c:if></h2>
        <c:choose>
            <c:when test="${empty reviews}"><p class="small text-muted mb-0"><fmt:message key="review.none"/></p></c:when>
            <c:otherwise>
                <div class="row row-cols-1 row-cols-md-2 g-3">
                    <c:forEach items="${reviews}" var="r">
                        <div class="col"><div class="sb-card sb-card-body h-100">
                            <div class="d-flex justify-content-between align-items-center mb-1">
                                <t:stars value="${r.rating}"/>
                                <span class="small text-muted">${sb:dateTime(r.createdAt)}</span>
                            </div>
                            <c:if test="${not empty r.comment}"><p class="small mb-1"><c:out value="${r.comment}"/></p></c:if>
                            <div class="small text-muted"><c:out value="${r.reviewerName}"/> · <fmt:message key="review.verifiedPickup"/></div>
                        </div></div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</t:page>
