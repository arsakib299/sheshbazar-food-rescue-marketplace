<t:page title="location.title" active="home">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center">
        <div class="col-12 mw-form">
            <h1 class="mt-2"><fmt:message key="location.heading"/></h1>
            <p class="text-muted"><fmt:message key="location.sub"/></p>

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
                                    <input class="form-check-input" type="radio" name="zoneId" value="${z.id}" ${loc.zoneId == z.id ? 'checked' : ''} required>
                                    <span><strong><c:out value="${z.displayName(lang)}"/></strong>
                                        <span class="d-block small text-muted"><fmt:message key="zoneType.${z.type}"/> · <c:out value="${z.district}"/></span></span>
                                </label>
                            </c:forEach>
                        </div>
                    </fieldset>
                    <button type="submit" class="btn btn-primary w-100 mt-3"><fmt:message key="location.useZone"/></button>
                </form>
            </section>

            <section class="sb-card sb-card-body mb-3" aria-labelledby="gps-h">
                <h2 class="h5" id="gps-h"><i class="bi bi-crosshair text-brand" aria-hidden="true"></i> <fmt:message key="location.gps"/></h2>
                <p class="small text-muted"><fmt:message key="location.gpsText"/></p>
                <form method="post" action="${ctx}/location">
                    <t:csrf/>
                    <input type="hidden" name="mode" value="gps">
                    <input type="hidden" name="lat" value="">
                    <input type="hidden" name="lon" value="">
                    <input type="hidden" name="back" value="<c:out value='${back}'/>">
                    <button type="button" class="btn btn-outline-primary w-100" data-use-gps data-submit data-status="gps-status"><fmt:message key="gps.useMine"/></button>
                    <p class="small text-muted mt-2 mb-0" id="gps-status" role="status"></p>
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
