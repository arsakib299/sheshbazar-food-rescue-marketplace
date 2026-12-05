<t:page title="account.title" active="account">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="cu" value="${account.customer}"/>
    <div class="page-head">
        <h1><fmt:message key="nav.hello"><fmt:param value="${fn:escapeXml(cu.firstName)}"/></fmt:message></h1>
        <form method="post" action="${ctx}/logout"><t:csrf/><button class="btn btn-sm btn-outline-primary"><i class="bi bi-box-arrow-right" aria-hidden="true"></i><fmt:message key="nav.logout"/></button></form>
    </div>

    <section aria-labelledby="sav-h">
        <h2 class="h4" id="sav-h"><i class="bi bi-piggy-bank text-accent" aria-hidden="true"></i> <fmt:message key="account.savings"/></h2>
        <div class="row g-3">
            <div class="col-12 col-md-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="account.saved"/></div><div class="stat-value">${account.savings.savings}</div></div></div>
            <div class="col-6 col-md-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="account.rescued"/></div><div class="stat-value">${account.savings.itemsRescued}</div></div></div>
            <div class="col-6 col-md-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="account.pickups"/></div><div class="stat-value">${account.savings.completedOrders}</div></div></div>
        </div>
        <p class="small text-muted mt-2"><fmt:message key="account.savingsNote"/></p>
    </section>

    <div class="row g-4 mt-1">
        <div class="col-lg-7">
            <section class="sb-card sb-card-body" aria-labelledby="loc-h">
                <h2 class="h5" id="loc-h"><i class="bi bi-geo-alt text-brand" aria-hidden="true"></i> <fmt:message key="account.places"/></h2>
                <p class="small text-muted"><fmt:message key="account.placesText"/></p>
                <c:forEach items="${account.labels}" var="lab">
                    <c:set var="current" value="${null}"/>
                    <c:forEach items="${account.savedLocations}" var="sl"><c:if test="${sl.label == lab}"><c:set var="current" value="${sl}"/></c:if></c:forEach>
                    <form method="post" action="${ctx}/customer/account" class="row g-2 align-items-end mb-2">
                        <t:csrf/>
                        <input type="hidden" name="label" value="${lab}">
                        <div class="col-12 col-sm-7">
                            <label class="form-label" for="z-${lab}"><fmt:message key="label.${lab}"/></label>
                            <select class="form-select" id="z-${lab}" name="zoneId" required>
                                <%-- Not saved yet: show a placeholder instead of pre-selecting the first zone as if it were saved. --%>
                                <c:if test="${empty current}"><option value="" selected disabled><fmt:message key="common.choose"/></option></c:if>
                                <c:forEach items="${account.zones}" var="z"><option value="${z.id}" ${current.zone.id == z.id ? 'selected' : ''}><c:out value="${z.displayName(lang)}"/></option></c:forEach>
                            </select>
                        </div>
                        <div class="col-auto"><button class="btn btn-soft" name="action" value="save"><fmt:message key="common.save"/></button></div>
                        <c:if test="${not empty current}"><div class="col-auto"><button class="btn btn-link text-danger" name="action" value="delete"><fmt:message key="cart.remove"/></button></div></c:if>
                    </form>
                </c:forEach>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="sb-card sb-card-body">
                <h2 class="h5"><fmt:message key="shop.account"/></h2>
                <dl class="dl-tight mb-0">
                    <dt><fmt:message key="field.fullName"/></dt><dd><c:out value="${cu.fullName}"/></dd>
                    <dt><fmt:message key="field.mobile"/></dt>
                    <dd><c:out value="${cu.mobile}"/></dd>
                    <dt><fmt:message key="field.email"/></dt>
                    <dd><c:out value="${cu.email}"/>
                        <c:choose>
                            <c:when test="${cu.emailVerified}"><span class="sb-badge tone-success"><fmt:message key="shop.emailVerified"/></span></c:when>
                            <c:otherwise><a class="sb-badge tone-warning" href="${ctx}/verify-email"><fmt:message key="shop.verifyEmail"/></a></c:otherwise>
                        </c:choose></dd>
                    <dt><fmt:message key="payment.CASH_ON_PICKUP"/></dt>
                    <dd class="mb-0"><c:choose>
                        <c:when test="${cu.codAllowed}"><span class="sb-badge tone-success"><fmt:message key="account.codOn"/></span></c:when>
                        <c:otherwise><span class="sb-badge tone-danger"><fmt:message key="account.codOff"/></span>
                            <div class="small text-muted mt-1"><fmt:message key="payment.codBlocked"/></div></c:otherwise>
                    </c:choose></dd>
                </dl>
            </section>
        </div>
    </div>

    <section class="sb-card sb-card-body mt-4" id="favourites" aria-labelledby="fav-h">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
            <h2 class="h5 mb-0" id="fav-h"><i class="bi bi-heart-fill text-danger" aria-hidden="true"></i> <fmt:message key="favourites.heading"/></h2>
            <form method="post" action="${ctx}/customer/favourites" class="d-flex align-items-center gap-2">
                <t:csrf/>
                <input type="hidden" name="action" value="emails">
                <input type="hidden" name="value" value="${dealEmails ? 'off' : 'on'}">
                <span class="small text-muted"><i class="bi bi-envelope" aria-hidden="true"></i>
                    <fmt:message key="${dealEmails ? 'favourites.emailsAreOn' : 'favourites.emailsAreOff'}"/></span>
                <button type="submit" class="btn btn-sm btn-outline-secondary"><fmt:message key="${dealEmails ? 'favourites.turnOff' : 'favourites.turnOn'}"/></button>
            </form>
        </div>
        <c:choose>
            <c:when test="${empty favShops}"><p class="text-muted small mb-0"><fmt:message key="favourites.empty"/></p></c:when>
            <c:otherwise>
                <div class="row row-cols-2 row-cols-md-3 row-cols-lg-6 g-3">
                    <c:forEach items="${favShops}" var="fs">
                        <div class="col">
                            <div class="sb-card sb-card-body h-100 text-center">
                                <a class="d-block text-decoration-none" href="${ctx}/shop?id=${fs.id}">
                                    <c:choose>
                                        <c:when test="${fs.hasLogo and not lowData}"><img class="store-logo mx-auto mb-2" src="${ctx}/media/shop?id=${fs.id}&amp;kind=logo&amp;v=${fs.logoVersion}" alt="" width="56" height="56" loading="lazy"></c:when>
                                        <c:otherwise><div class="store-icon mx-auto mb-2"><i class="bi bi-shop" aria-hidden="true"></i></div></c:otherwise>
                                    </c:choose>
                                    <div class="fw-semibold text-body small"><c:out value="${fs.name}"/></div>
                                    <div class="small text-muted"><c:out value="${fs.zoneName}"/></div>
                                </a>
                                <div class="mt-2"><t:favouriteButton shopId="${fs.id}" saved="true" back="/customer/account#favourites" small="true"/></div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <t:appCard/>
    <t:inviteCard invite="${invite}" link="${inviteLink}"/>
</t:page>
