<t:page title="home.title" active="home">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <%-- Location + search: the two things a customer does first --%>
    <div class="d-flex align-items-center justify-content-between gap-2 flex-wrap mt-1 mb-3">
        <a class="btn btn-soft loc-btn" href="${ctx}/location?back=/home">
            <i class="bi ${empty loc ? 'bi-geo-alt' : (loc.gps ? 'bi-crosshair' : 'bi-geo-alt-fill')}" aria-hidden="true"></i>
            <c:choose>
                <c:when test="${empty loc}"><fmt:message key="home.setLocation"/></c:when>
                <c:otherwise><span class="text-truncate"><c:out value="${loc.displayName(lang)}"/></span> <span class="small fw-normal flex-shrink-0">· <fmt:message key="home.change"/></span></c:otherwise>
            </c:choose>
        </a>
        <c:if test="${home.totalAvailable > 0}"><span class="small text-muted"><fmt:message key="home.liveCount"><fmt:param value="${home.totalAvailable}"/></fmt:message></span></c:if>
    </div>
    <form class="mb-3 position-relative home-search" method="get" action="${ctx}/deals" role="search">
        <label class="visually-hidden" for="home-q"><fmt:message key="search.label"/></label>
        <div class="input-group input-group-lg">
            <span class="input-group-text bg-white d-none d-sm-flex"><i class="bi bi-search" aria-hidden="true"></i></span>
            <input class="form-control" id="home-q" name="q" type="search" maxlength="60" autocomplete="off" role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="home-q-list" data-suggest="${ctx}/api/suggest" placeholder="<fmt:message key='search.placeholder'/>">
            <button class="btn btn-primary" type="submit" aria-label="<fmt:message key='search.go'/>"><i class="bi bi-search d-sm-none" aria-hidden="true"></i><span class="d-none d-sm-inline"><fmt:message key="search.go"/></span></button>
        </div>
        <ul class="suggest-list" id="home-q-list" role="listbox" hidden
            aria-label="<fmt:message key='suggest.label'/>" data-t-deal="<fmt:message key='suggest.deal'/>"
            data-t-shop="<fmt:message key='suggest.shop'/>" data-t-none="<fmt:message key='suggest.none'/>"
            data-t-off="<fmt:message key='suggest.off'/>"></ul>
    </form>

    <section class="sb-hero" aria-labelledby="hero-h">
        <i class="bi bi-basket2 sb-hero-art" aria-hidden="true"></i>
        <h1 class="h2" id="hero-h"><fmt:message key="home.heroTitle"/></h1>
        <p class="mb-3"><fmt:message key="home.heroText"/></p>
        <a class="btn btn-light fw-semibold" href="${ctx}/deals?sort=EXPIRING"><fmt:message key="home.heroCta"/></a>
    </section>

    <nav class="sb-chips mt-3" aria-label="<fmt:message key='home.categories'/>">
        <c:forEach items="${categories}" var="cat">
            <a class="sb-chip" href="${ctx}/deals?category=${cat}"><fmt:message key="category.${cat}"/></a>
        </c:forEach>
        <a class="sb-chip" href="${ctx}/deals?type=RESCUE_BOX"><i class="bi bi-gift" aria-hidden="true"></i><fmt:message key="deal.box"/></a>
    </nav>

    <c:choose>
        <c:when test="${home.totalAvailable == 0}">
            <div class="mt-4"><t:empty icon="basket" title="home.emptyTitle" text="home.emptyText"/></div>
        </c:when>
        <c:otherwise>
            <c:choose>
                <c:when test="${empty loc}">
                    <div class="sb-promo mt-4">
                        <i class="bi bi-geo-alt" aria-hidden="true"></i>
                        <div class="flex-grow-1"><strong><fmt:message key="home.nearbyPromptTitle"/></strong>
                            <div class="small"><fmt:message key="home.nearbyPrompt"/></div></div>
                        <a class="btn btn-accent" href="${ctx}/location?back=/home"><fmt:message key="home.setLocation"/></a>
                    </div>
                </c:when>
                <c:otherwise>
                    <t:dealSection id="nearby-h" title="home.nearby" icon="geo-alt" items="${home.nearby}" more="/deals?sort=NEAREST&radius=5" emptyKey="home.nearbyEmpty"/>
                </c:otherwise>
            </c:choose>
            <fmt:message key="home.expiringWithin" var="expiringNote"><fmt:param value="${home.expiringHours}"/></fmt:message>
            <t:dealSection id="expiring-h" title="home.expiringSoon" icon="hourglass-split" items="${home.expiringSoon}" more="/deals?sort=EXPIRING" emptyKey="home.expiringEmpty" note="${expiringNote}"/>
            <t:dealSection id="flash-h" title="home.flash" icon="lightning-charge" items="${home.flashDeals}" more="/deals?sort=DISCOUNT" emptyKey="home.flashEmpty"/>
            <c:if test="${not empty home.rescueBoxes}">
                <t:dealSection id="box-h" title="home.boxes" icon="gift" items="${home.rescueBoxes}" more="/deals?type=RESCUE_BOX"/>
            </c:if>
        </c:otherwise>
    </c:choose>

    <c:if test="${not empty home.popularStores}">
        <section aria-labelledby="stores-h">
            <div class="sb-section-title"><h2 id="stores-h"><i class="bi bi-shop text-accent" aria-hidden="true"></i> <fmt:message key="home.stores"/></h2></div>
            <div class="row row-cols-2 row-cols-md-3 row-cols-lg-6 g-3">
                <c:forEach items="${home.popularStores}" var="s">
                    <div class="col">
                        <a class="sb-card sb-card-body d-block text-decoration-none h-100 text-center" href="${ctx}/shop?id=${s.id}">
                            <c:choose>
                                <c:when test="${s.hasLogo and not lowData}"><img class="store-logo mx-auto mb-2" src="${ctx}/media/shop?id=${s.id}&amp;kind=logo&amp;v=${s.logoVersion}" alt="" width="56" height="56" loading="lazy" decoding="async"></c:when>
                                <c:otherwise><div class="store-icon mx-auto mb-2"><i class="bi bi-shop" aria-hidden="true"></i></div></c:otherwise>
                            </c:choose>
                            <div class="fw-semibold text-body small"><c:out value="${s.name}"/>
                                <i class="bi bi-patch-check-fill verified" aria-hidden="true"></i></div>
                            <t:demoBadge shop="${s}"/>
                            <div class="small text-muted"><c:out value="${s.zoneName}"/></div>
                        </a>
                    </div>
                </c:forEach>
            </div>
        </section>
    </c:if>
    <t:impact impact="${impact}"/>
</t:page>
