<t:page title="shopPage.title" active="deals">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="s" value="${page.shop}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/deals"><fmt:message key="nav.deals"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${s.name}"/></li>
        </ol>
    </nav>
    <section class="sb-card sb-card-body mt-2">
        <div class="d-flex gap-3 align-items-start">
            <div class="store-icon flex-shrink-0"><i class="bi bi-shop" aria-hidden="true"></i></div>
            <div class="min-w-0">
                <h1 class="h2 mb-1"><c:out value="${s.name}"/></h1>
                <p class="mb-1"><span class="sb-badge tone-success"><i class="bi bi-patch-check-fill" aria-hidden="true"></i><fmt:message key="shop.verified"/></span>
                    <span class="small text-muted"><fmt:message key="shopCategory.${s.category}"/></span></p>
                <p class="small text-muted mb-0"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${s.address}"/>, <c:out value="${s.area}"/>
                    · <c:out value="${s.zoneName}"/><c:if test="${not empty page.distanceKm}"> · ${sb:km(page.distanceKm)}</c:if></p>
            </div>
        </div>
    </section>
    <div class="sb-section-title"><h2><fmt:message key="shopPage.deals"/></h2></div>
    <c:choose>
        <c:when test="${empty page.deals}"><t:empty icon="basket" title="shopPage.emptyTitle" text="shopPage.emptyText" href="/deals" action="home.seeAll"/></c:when>
        <c:otherwise>
            <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
                <c:forEach items="${page.deals}" var="d"><div class="col"><t:dealCard l="${d}"/></div></c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</t:page>
