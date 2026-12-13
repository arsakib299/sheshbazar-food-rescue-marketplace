<t:page title="cart.title" active="cart">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <h1 class="mt-2"><fmt:message key="cart.heading"/></h1>
    <c:choose>
        <c:when test="${empty view.groups and empty view.unavailable}">
            <t:empty icon="bag" title="cart.emptyTitle" text="cart.emptyText" href="/deals" action="cart.browse"/>
        </c:when>
        <c:otherwise>
            <div class="row g-4">
                <div class="col-lg-8">
                    <c:if test="${not empty view.unavailable}">
                        <div class="alert alert-warning" role="status"><i class="bi bi-exclamation-triangle" aria-hidden="true"></i>
                            <div><strong><fmt:message key="cart.unavailableTitle"/></strong>
                                <ul class="mb-0 small">
                                    <c:forEach items="${view.unavailable}" var="u">
                                        <li class="d-flex justify-content-between align-items-center gap-2"><span><c:out value="${u.listing.title}"/></span>
                                            <form method="post" action="${ctx}/cart"><t:csrf/><input type="hidden" name="action" value="remove"><input type="hidden" name="listingId" value="${u.listing.id}">
                                                <button class="btn btn-sm btn-link"><fmt:message key="cart.remove"/></button></form></li>
                                    </c:forEach>
                                </ul></div>
                        </div>
                    </c:if>
                    <c:forEach items="${view.groups}" var="group">
                        <c:set var="first" value="${group[0].listing}"/>
                        <section class="sb-card mb-3" aria-label="${fn:escapeXml(first.shop.name)}">
                            <div class="sb-card-body pb-2 d-flex justify-content-between flex-wrap gap-2">
                                <div><i class="bi bi-shop text-brand" aria-hidden="true"></i> <strong><c:out value="${first.shop.name}"/></strong> <t:demoBadge shop="${first.shop}"/>
                                    <div class="small text-muted"><c:out value="${first.shop.address}"/></div></div>
                            </div>
                            <ul class="list-unstyled mb-0">
                                <c:forEach items="${group}" var="line">
                                    <li class="sb-card-body border-top py-3">
                                        <div class="d-flex justify-content-between gap-2 flex-wrap">
                                            <div class="prod-line">
                                            <t:thumb productId="${line.listing.imageProductId}" version="${line.listing.imageVersion}"/>
                                            <div class="min-w-0">
                                                <a class="fw-semibold" href="${ctx}/listing?id=${line.listing.id}"><c:out value="${line.listing.title}"/></a>
                                                <div class="small text-muted">${line.listing.payablePrice}
                                                    <c:if test="${line.listing.discountPercent > 0}"><span class="price-was">${line.listing.originalPrice}</span></c:if>
                                                    · <fmt:message key="listingPage.pickup"/> ${sb:pickupWindow(line.listing.pickupWindow)}</div>
                                                <t:itemExpiry l="${line.listing}"/><t:countdown end="${line.listing.endsAt}" label="deal.endsIn"/>
                                            </div>
                                            </div>
                                            <div class="d-flex align-items-center gap-2">
                                                <form method="post" action="${ctx}/cart" class="d-flex align-items-center gap-1">
                                                    <t:csrf/>
                                                    <input type="hidden" name="action" value="update">
                                                    <input type="hidden" name="listingId" value="${line.listing.id}">
                                                    <label class="visually-hidden" for="q-${line.listing.id}"><fmt:message key="common.qty"/></label>
                                                    <select class="form-select form-select-sm" id="q-${line.listing.id}" name="qty" data-autosubmit>
                                                        <c:forEach begin="1" end="${line.maxQuantity}" var="n"><option value="${n}" ${n == line.quantity ? 'selected' : ''}>${n}</option></c:forEach>
                                                    </select>
                                                    <noscript><button class="btn btn-sm btn-soft"><fmt:message key="common.save"/></button></noscript>
                                                </form>
                                                <strong class="nowrap">${line.lineTotal}</strong>
                                                <form method="post" action="${ctx}/cart"><t:csrf/><input type="hidden" name="action" value="remove"><input type="hidden" name="listingId" value="${line.listing.id}">
                                                    <button class="sb-icon-btn" title="<fmt:message key='cart.remove'/>"><i class="bi bi-trash" aria-hidden="true"></i><span class="visually-hidden"><fmt:message key="cart.remove"/></span></button></form>
                                            </div>
                                        </div>
                                    </li>
                                </c:forEach>
                            </ul>
                        </section>
                    </c:forEach>
                </div>
                <div class="col-lg-4">
                    <aside class="sb-card sb-card-body" aria-labelledby="sum-h">
                        <h2 class="h5" id="sum-h"><fmt:message key="cart.summary"/></h2>
                        <c:if test="${not view.savings.zero}">
                            <dl class="d-flex justify-content-between mb-1"><dt class="fw-normal"><fmt:message key="cart.regular"/></dt><dd class="mb-0 price-was">${view.originalTotal}</dd></dl>
                            <dl class="d-flex justify-content-between mb-1 text-accent"><dt class="fw-normal"><fmt:message key="cart.youSave"/></dt><dd class="mb-0 fw-semibold">${view.savings}</dd></dl>
                        </c:if>
                        <dl class="d-flex justify-content-between fs-5"><dt><fmt:message key="common.total"/></dt><dd class="mb-0 fw-bold">${view.total}</dd></dl>
                        <p class="small text-muted"><i class="bi bi-info-circle" aria-hidden="true"></i> <fmt:message key="cart.note"/></p>
                        <c:if test="${view.checkoutReady}">
                            <div class="sticky-action"><a class="btn btn-primary btn-lg w-100" href="${ctx}/checkout"><fmt:message key="cart.checkout"/></a></div>
                        </c:if>
                    </aside>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</t:page>
