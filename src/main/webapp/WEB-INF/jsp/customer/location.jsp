<t:page title="location.title" active="home" map="true">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center">
        <div class="col-12 col-lg-10 col-xl-9">
            <a class="back-link mt-1" href="${ctx}<c:out value='${back}'/>"><i class="bi bi-arrow-left" aria-hidden="true"></i><fmt:message key="common.back"/></a>
            <h1 class="mt-1"><fmt:message key="location.heading"/></h1>
            <p class="text-muted"><fmt:message key="location.sub"/></p>

            <c:if test="${not empty popular}">
                <section class="mb-4" aria-labelledby="popular-h">
                    <h2 class="h5" id="popular-h"><i class="bi bi-star text-accent" aria-hidden="true"></i> <fmt:message key="location.popular"/></h2>
                    <div class="d-flex gap-2 flex-wrap">
                        <c:forEach items="${popular}" var="pz">
                            <form method="post" action="${ctx}/location">
                                <t:csrf/>
                                <input type="hidden" name="mode" value="zone">
                                <input type="hidden" name="zoneId" value="${pz.id}">
                                <input type="hidden" name="back" value="<c:out value='${back}'/>">
                                <button class="sb-chip sb-chip-place ${loc.zoneId == pz.id and not loc.gps ? 'active' : ''}" type="submit">
                                    <i class="bi ${pz.type == 'CAMPUS' ? 'bi-mortarboard' : 'bi-geo-alt'}" aria-hidden="true"></i>
                                    <span><span class="d-block"><c:out value="${pz.displayName(lang)}"/></span>
                                        <c:if test="${not empty pz.locality}"><span class="d-block fw-normal small"><c:out value="${pz.locality}"/></span></c:if></span>
                                </button>
                            </form>
                        </c:forEach>
                    </div>
                </section>
            </c:if>

            <c:if test="${not empty saved}">
                <section class="mb-4" aria-labelledby="saved-h">
                    <h2 class="h5" id="saved-h"><fmt:message key="location.saved"/></h2>
                    <div class="d-flex gap-2 flex-wrap">
                        <c:forEach items="${saved}" var="sl">
                            <form method="post" action="${ctx}/location">
                                <t:csrf/>
                                <input type="hidden" name="mode" value="saved">
                                <input type="hidden" name="label" value="${sl.label}">
                                <input type="hidden" name="back" value="<c:out value='${back}'/>">
                                <button class="sb-chip" type="submit"><i class="bi ${sl.label == 'HOME' ? 'bi-house' : (sl.label == 'UNIVERSITY' ? 'bi-mortarboard' : 'bi-briefcase')}" aria-hidden="true"></i>
                                    <fmt:message key="label.${sl.label}"/> · <c:out value="${sl.zone.displayName(lang)}"/></button>
                            </form>
                        </c:forEach>
                    </div>
                </section>
            </c:if>

            <%-- Interactive map: progressive enhancement (location-map.js). Without JavaScript the zone list below still works. --%>
            <section class="sb-card sb-card-body mb-4" aria-labelledby="map-h" id="map-section" hidden
                     data-api="${ctx}/api/geo" data-shop-url="${ctx}/shop?id="
                     data-lat="${empty loc ? '' : loc.point.lat}" data-lon="${empty loc ? '' : loc.point.lon}"
                     data-t-searching="<fmt:message key='map.searching'/>" data-t-noresults="<fmt:message key='map.noResults'/>"
                     data-t-provider="<fmt:message key='map.providerDown'/>" data-t-zone="<fmt:message key='map.zoneResult'/>"
                     data-t-locating="<fmt:message key='gps.locating'/>" data-t-denied="<fmt:message key='gps.denied'/>"
                     data-t-pinhint="<fmt:message key='map.pinHint'/>" data-t-addrfail="<fmt:message key='map.addressUnavailable'/>"
                     data-t-shops="<fmt:message key='map.nearbyShops'/>" data-t-zones="<fmt:message key='map.nearbyZones'/>"
                     data-t-noshops="<fmt:message key='map.noShops'/>" data-t-deals="<fmt:message key='map.deals'/>">
                <h2 class="h5" id="map-h"><i class="bi bi-map text-brand" aria-hidden="true"></i> <fmt:message key="map.heading"/></h2>
                <form class="mb-2 position-relative" id="place-search" role="search">
                    <label class="visually-hidden" for="place-q"><fmt:message key="map.searchLabel"/></label>
                    <div class="input-group">
                        <input class="form-control" id="place-q" type="search" maxlength="100" autocomplete="off"
                               role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="place-suggest"
                               placeholder="<fmt:message key='map.searchPlaceholder'/>">
                        <button class="btn btn-primary" type="submit"><i class="bi bi-search" aria-hidden="true"></i><span class="d-none d-sm-inline"><fmt:message key="search.go"/></span></button>
                    </div>
                    <%-- Live suggestions from SheshBazar pickup zones while typing (location-map.js); the full map search runs on Enter / Search. --%>
                    <ul class="suggest-list" id="place-suggest" role="listbox" hidden aria-label="<fmt:message key='map.suggestLabel'/>"
                        data-t-none="<fmt:message key='map.suggestNone'/>" data-t-all="<fmt:message key='map.searchAll'/>"
                        data-t-zone="<fmt:message key='map.zoneResult'/>"></ul>
                </form>
                <ul class="list-unstyled map-results mb-2" id="place-results" aria-live="polite"></ul>
                <div class="d-flex gap-2 flex-wrap mb-2">
                    <button type="button" class="btn btn-sm btn-soft" id="use-current"><i class="bi bi-crosshair" aria-hidden="true"></i><fmt:message key="gps.useMine"/></button>
                    <button type="button" class="btn btn-sm btn-outline-primary" id="load-map" hidden><i class="bi bi-map" aria-hidden="true"></i><fmt:message key="map.load"/></button>
                </div>
                <div class="map-box" id="map" role="application" aria-label="<fmt:message key='map.aria'/>"></div>
                <p class="small text-muted mt-1 mb-2" id="map-hint"><fmt:message key="map.pinHint"/></p>
                <p class="small mb-2" id="map-status" role="status" aria-live="polite"></p>
                <div class="pick-panel" id="pick-panel" hidden>
                    <div class="fw-semibold"><i class="bi bi-geo-alt-fill text-accent" aria-hidden="true"></i> <span id="pick-name"></span></div>
                    <div class="small text-muted" id="pick-address"></div>
                    <form method="post" action="${ctx}/location" class="mt-2">
                        <t:csrf/>
                        <input type="hidden" name="mode" value="map">
                        <input type="hidden" name="lat" id="pick-lat">
                        <input type="hidden" name="lon" id="pick-lon">
                        <input type="hidden" name="label" id="pick-label">
                        <input type="hidden" name="back" value="<c:out value='${back}'/>">
                        <button type="submit" class="btn btn-primary w-100" id="pick-submit"><fmt:message key="map.useThis"/></button>
                    </form>
                </div>
                <div class="row g-3 mt-1" id="nearby" hidden>
                    <div class="col-md-6"><h3 class="h6" id="nearby-shops-h"></h3><ul class="list-unstyled small mb-0" id="nearby-shops"></ul></div>
                    <div class="col-md-6"><h3 class="h6" id="nearby-zones-h"></h3><ul class="list-unstyled small mb-0" id="nearby-zones"></ul></div>
                </div>
                <p class="small text-muted mt-3 mb-0"><fmt:message key="map.privacy"/></p>
            </section>

            <section class="sb-card sb-card-body mb-3" aria-labelledby="zone-h">
                <h2 class="h5" id="zone-h"><i class="bi bi-signpost-2 text-brand" aria-hidden="true"></i> <fmt:message key="location.zone"/></h2>
                <form method="post" action="${ctx}/location">
                    <t:csrf/>
                    <input type="hidden" name="mode" value="zone">
                    <input type="hidden" name="back" value="<c:out value='${back}'/>">
                    <fieldset>
                        <legend class="visually-hidden"><fmt:message key="location.zone"/></legend>
                        <div class="d-grid gap-2">
                            <c:forEach items="${zones}" var="z">
                                <label class="sb-choice">
                                    <input class="form-check-input" type="radio" name="zoneId" value="${z.id}" ${loc.zoneId == z.id and not loc.gps ? 'checked' : ''} required>
                                    <span><strong><c:out value="${z.displayName(lang)}"/></strong>
                                        <span class="d-block small text-muted"><fmt:message key="zoneType.${z.type}"/> ·
                                            <c:if test="${not empty z.locality}"><c:out value="${z.locality}"/> · </c:if><c:out value="${z.district}"/></span></span>
                                </label>
                            </c:forEach>
                        </div>
                    </fieldset>
                    <button type="submit" class="btn btn-primary w-100 mt-3"><fmt:message key="location.useZone"/></button>
                </form>
            </section>

            <c:if test="${not empty loc}">
                <form method="post" action="${ctx}/location" class="text-center">
                    <t:csrf/>
                    <input type="hidden" name="mode" value="clear">
                    <input type="hidden" name="back" value="<c:out value='${back}'/>">
                    <button class="btn btn-link" type="submit"><fmt:message key="location.clear"/></button>
                </form>
            </c:if>
        </div>
    </div>
</t:page>
