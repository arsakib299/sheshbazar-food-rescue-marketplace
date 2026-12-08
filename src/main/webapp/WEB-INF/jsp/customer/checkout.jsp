<t:page title="checkout.title" active="cart">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/cart"><fmt:message key="cart.heading"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><fmt:message key="checkout.title"/></li>
        </ol>
    </nav>
    <h1 class="mt-2"><fmt:message key="checkout.heading"/></h1>
    <c:choose>
        <c:when test="${not view.checkoutReady}">
            <t:empty icon="bag" title="cart.emptyTitle" text="cart.emptyText" href="/deals" action="cart.browse"/>
        </c:when>
        <c:otherwise>
            <div class="row g-4">
                <div class="col-lg-7">
                    <c:forEach items="${view.groups}" var="group">
                        <c:set var="first" value="${group[0].listing}"/>
                        <section class="sb-card sb-card-body mb-3">
                            <h2 class="h5 mb-1"><i class="bi bi-shop text-brand" aria-hidden="true"></i> <c:out value="${first.shop.name}"/></h2>
                            <p class="small text-muted mb-2"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${first.shop.address}"/></p>
                            <t:demoBadge shop="${first.shop}" notice="true"/>
                            <ul class="list-unstyled small mb-2">
                                <c:forEach items="${group}" var="line">
                                    <li class="d-flex justify-content-between py-1 border-bottom"><span class="prod-line"><t:thumb productId="${line.listing.imageProductId}" version="${line.listing.imageVersion}" size="sm"/><span>${line.quantity} × <c:out value="${line.listing.title}"/>
                                        <span class="d-block text-muted">${line.listing.payablePrice}<c:if test="${line.listing.discountPercent > 0}"> <span class="price-was"><span class="visually-hidden"><fmt:message key="deal.was"/></span>${line.listing.originalPrice}</span> · <fmt:message key="deal.off"><fmt:param value="${line.listing.discountPercent}"/></fmt:message></c:if></span></span></span><span class="nowrap">${line.lineTotal}</span></li>
                                </c:forEach>
                            </ul>
                            <p class="small mb-0"><i class="bi bi-clock" aria-hidden="true"></i> <fmt:message key="listingPage.pickup"/>:
                                <c:forEach items="${group}" var="line" varStatus="st"><c:if test="${st.first}">${sb:pickupWindow(line.listing.pickupWindow)}</c:if></c:forEach></p>
                        </section>
                    </c:forEach>
                </div>
                <div class="col-lg-5">
                    <aside class="sb-card sb-card-body next-panel">
                        <h2 class="h5"><fmt:message key="checkout.howItWorks"/></h2>
                        <ol class="small ps-3">
                            <li><fmt:message key="checkout.step1"><fmt:param value="${holdMinutes}"/></fmt:message></li>
                            <li><fmt:message key="checkout.step2"/></li>
                            <li><fmt:message key="checkout.step3"/></li>
                        </ol>
                        <p class="small text-muted"><i class="bi bi-arrow-counterclockwise" aria-hidden="true"></i> <fmt:message key="listingPage.cancellationText"/></p>
                        <c:if test="${not view.savings.zero}">
                            <dl class="d-flex justify-content-between mb-1"><dt class="fw-normal"><fmt:message key="cart.regular"/></dt><dd class="mb-0 price-was">${view.originalTotal}</dd></dl>
                            <dl class="d-flex justify-content-between mb-1 text-accent"><dt class="fw-normal"><fmt:message key="cart.youSave"/></dt><dd class="mb-0 fw-semibold">${view.savings}</dd></dl>
                        </c:if>
                        <dl class="d-flex justify-content-between fs-5"><dt><fmt:message key="common.total"/></dt><dd class="mb-0 fw-bold">${view.total}</dd></dl>
                        <form method="post" action="${ctx}/checkout" class="sticky-action">
                            <t:csrf/>
                            <button type="submit" class="btn btn-primary btn-lg w-100"><i class="bi bi-lock" aria-hidden="true"></i><fmt:message key="checkout.reserve"/></button>
                        </form>
                    </aside>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</t:page>
