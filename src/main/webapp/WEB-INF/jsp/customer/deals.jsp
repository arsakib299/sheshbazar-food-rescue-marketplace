<t:page title="deals.title" active="deals" map="${mapView}" mapScript="deals-map">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <h1><fmt:message key="deals.heading"/></h1>
        <a class="btn btn-sm btn-soft loc-btn" href="${ctx}/location?back=/deals">
            <i class="bi bi-geo-alt" aria-hidden="true"></i>
            <c:choose><c:when test="${empty loc}"><fmt:message key="home.setLocation"/></c:when><c:otherwise><span class="text-truncate"><c:out value="${loc.displayName(lang)}"/></span></c:otherwise></c:choose>
        </a>
    </div>

    <form method="get" action="${ctx}/deals" role="search" data-skeleton-target="#results">
        <div class="position-relative">
        <div class="input-group mb-2">
            <label class="visually-hidden" for="q"><fmt:message key="search.label"/></label>
            <input class="form-control" id="q" name="q" type="search" maxlength="60" autocomplete="off" role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="q-list" data-suggest="${ctx}/api/suggest" value="<c:out value='${criteria.text}'/>" placeholder="<fmt:message key='search.placeholder'/>">
            <button class="btn btn-primary" type="submit" aria-label="<fmt:message key='search.go'/>"><i class="bi bi-search" aria-hidden="true"></i><span class="d-none d-sm-inline"><fmt:message key="search.go"/></span></button>
        </div>
        <ul class="suggest-list" id="q-list" role="listbox" hidden
            aria-label="<fmt:message key='suggest.label'/>" data-t-deal="<fmt:message key='suggest.deal'/>"
            data-t-shop="<fmt:message key='suggest.shop'/>" data-t-none="<fmt:message key='suggest.none'/>"
            data-t-off="<fmt:message key='suggest.off'/>"></ul>
        </div>
        <details class="sb-card sb-card-body py-2 mb-3" ${not empty criteria.category or not empty criteria.type or not empty criteria.radiusKm or not empty criteria.diet or not empty criteria.freeFrom ? 'open' : ''}>
            <summary class="fw-semibold"><i class="bi bi-sliders" aria-hidden="true"></i> <fmt:message key="deals.filters"/></summary>
            <div class="row g-2 mt-1">
                <div class="col-6 col-md-3">
                    <label class="form-label" for="f-category"><fmt:message key="products.category"/></label>
                    <select class="form-select" id="f-category" name="category">
                        <option value=""><fmt:message key="common.all"/></option>
                        <c:forEach items="${categories}" var="cat"><option value="${cat}" ${criteria.category == cat ? 'selected' : ''}><fmt:message key="category.${cat}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-6 col-md-3">
                    <label class="form-label" for="f-type"><fmt:message key="deals.type"/></label>
                    <select class="form-select" id="f-type" name="type">
                        <option value=""><fmt:message key="common.all"/></option>
                        <option value="SINGLE" ${criteria.type == 'SINGLE' ? 'selected' : ''}><fmt:message key="deals.typeSingle"/></option>
                        <option value="RESCUE_BOX" ${criteria.type == 'RESCUE_BOX' ? 'selected' : ''}><fmt:message key="deal.box"/></option>
                    </select>
                </div>
                <div class="col-6 col-md-3">
                    <label class="form-label" for="f-radius"><fmt:message key="deals.radius"/></label>
                    <select class="form-select" id="f-radius" name="radius" ${empty loc ? 'disabled aria-describedby="radius-hint"' : ''}>
                        <option value=""><fmt:message key="deals.anyDistance"/></option>
                        <c:forEach items="${radii}" var="r"><option value="${r}" ${criteria.radiusKm == r ? 'selected' : ''}>${r} km</option></c:forEach>
                    </select>
                    <c:if test="${empty loc}"><div class="form-text" id="radius-hint"><fmt:message key="deals.radiusHint"/></div></c:if>
                </div>
                <div class="col-6 col-md-3">
                    <label class="form-label" for="f-sort"><fmt:message key="deals.sort"/></label>
                    <select class="form-select" id="f-sort" name="sort">
                        <c:forEach items="${sorts}" var="so">
                            <c:if test="${so != 'NEAREST' or not empty loc}"><option value="${so}" ${criteria.sort == so ? 'selected' : ''}><fmt:message key="sort.${so}"/></option></c:if>
                        </c:forEach>
                    </select>
                </div>
                <div class="col-6 col-md-3">
                    <label class="form-label" for="f-diet"><fmt:message key="diet.filter"/></label>
                    <select class="form-select" id="f-diet" name="diet">
                        <option value=""><fmt:message key="common.all"/></option>
                        <c:forEach items="${diets}" var="d"><option value="${d}" ${criteria.diet == d ? 'selected' : ''}><fmt:message key="${d.key}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-6 col-md-3">
                    <label class="form-label" for="f-free"><fmt:message key="diet.freeFrom"/></label>
                    <select class="form-select" id="f-free" name="free" aria-describedby="free-hint">
                        <option value=""><fmt:message key="diet.anyAllergen"/></option>
                        <c:forEach items="${allergens}" var="a"><option value="${a}" ${criteria.freeFrom == a ? 'selected' : ''}><fmt:message key="diet.without"><fmt:param><fmt:message key="${a.key}"/></fmt:param></fmt:message></option></c:forEach>
                    </select>
                    <div class="form-text" id="free-hint"><fmt:message key="diet.freeHint"/></div>
                </div>
                <div class="col-12 d-flex gap-2">
                    <button class="btn btn-primary" type="submit"><fmt:message key="common.apply"/></button>
                    <a class="btn btn-link" href="${ctx}/deals"><fmt:message key="common.reset"/></a>
                </div>
            </div>
        </details>
    </form>

    <div id="results" aria-live="polite">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
            <p class="small text-muted mb-0"><fmt:message key="deals.count"><fmt:param value="${fn:length(results)}"/></fmt:message></p>
            <nav class="btn-group btn-group-sm" aria-label="<fmt:message key='deals.view'/>">
                <a class="btn ${mapView ? 'btn-outline-primary' : 'btn-primary'}" href="<c:out value='${ctx}${listUrl}'/>" ${mapView ? '' : 'aria-current="page"'}><i class="bi bi-grid" aria-hidden="true"></i> <fmt:message key="deals.viewList"/></a>
                <a class="btn ${mapView ? 'btn-primary' : 'btn-outline-primary'}" href="<c:out value='${ctx}${mapUrl}'/>" ${mapView ? 'aria-current="page"' : ''}><i class="bi bi-map" aria-hidden="true"></i> <fmt:message key="deals.viewMap"/></a>
            </nav>
        </div>
        <c:choose>
            <c:when test="${empty results}">
                <t:empty icon="search" title="deals.emptyTitle" text="deals.emptyText" href="/deals" action="common.reset"/>
            </c:when>
            <c:when test="${mapView}">
                <div id="deals-map" class="deals-map" hidden
                     data-t-deals="<fmt:message key='deals.mapDeals'/>" data-t-from="<fmt:message key='deals.mapFrom'/>"
                     data-t-open="<fmt:message key='deals.mapOpen'/>"
                     <c:if test="${not empty loc}">data-origin-lat="${loc.point.lat}" data-origin-lon="${loc.point.lon}"</c:if>></div>
                <%-- The same shops as a plain list: shown when JavaScript or the map tiles are unavailable. --%>
                <ul id="deal-pins" class="list-unstyled deals-map-fallback">
                    <c:forEach items="${pins}" var="p">
                        <li class="sb-card sb-card-body mb-2" data-lat="${p.lat}" data-lon="${p.lon}" data-name="<c:out value='${p.name}'/>"
                            data-count="${p.deals}" data-price="<c:out value='${p.fromPrice}'/>" data-href="${ctx}/shop?id=${p.shopId}">
                            <a href="${ctx}/shop?id=${p.shopId}"><c:out value="${p.name}"/></a>
                            <span class="small text-muted">· ${p.deals} <fmt:message key="deals.mapDeals"/> · <fmt:message key="deals.mapFrom"/> ${p.fromPrice}</span>
                        </li>
                    </c:forEach>
                </ul>
            </c:when>
            <c:otherwise>
                <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
                    <c:forEach items="${results}" var="d"><div class="col"><t:dealCard l="${d}"/></div></c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</t:page>
