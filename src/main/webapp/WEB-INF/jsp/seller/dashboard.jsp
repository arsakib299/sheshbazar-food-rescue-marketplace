<t:page title="sellerDash.title" active="dashboard">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <div>
            <h1><fmt:message key="sellerDash.heading"><fmt:param value="${fn:escapeXml(me.name)}"/></fmt:message></h1>
            <p class="text-muted mb-0"><c:out value="${seller.shop.name}"/> · <t:status value="${seller.status}" prefix="status.seller"/></p>
        </div>
        <a class="btn btn-primary" href="${ctx}/seller/products"><i class="bi bi-plus-lg" aria-hidden="true"></i><fmt:message key="sellerDash.addStock"/></a>
    </div>
    <t:verificationBanner seller="${seller}"/>

    <c:if test="${not checklist.complete}">
        <section class="sb-card sb-card-body mb-4 onboarding" aria-labelledby="onb-h">
            <div class="d-flex justify-content-between align-items-start flex-wrap gap-2">
                <div>
                    <h2 class="h4 mb-1" id="onb-h"><fmt:message key="onboarding.heading"/></h2>
                    <p class="small text-muted mb-0"><fmt:message key="onboarding.sub"/></p>
                </div>
                <span class="onboarding-count"><fmt:message key="onboarding.progress"><fmt:param value="${checklist.done}"/><fmt:param value="${checklist.total}"/></fmt:message></span>
            </div>
            <div class="onboarding-bar mt-3" role="progressbar" aria-labelledby="onb-h" aria-valuemin="0" aria-valuemax="${checklist.total}" aria-valuenow="${checklist.done}">
                <%-- width as an SVG attribute: the security policy blocks inline styles --%><svg width="${checklist.percent}%" aria-hidden="true"></svg>
            </div>
            <ol class="onboarding-steps list-unstyled mb-0 mt-3">
                <c:forEach items="${checklist.steps}" var="s">
                    <li class="${s.done ? 'done' : ''} ${checklist.nextKey == s.key ? 'next' : ''}">
                        <span class="onboarding-mark" aria-hidden="true"><i class="bi bi-${s.done ? 'check-lg' : s.icon}"></i></span>
                        <span class="onboarding-text">
                            <strong><fmt:message key="onboarding.step.${s.key}"/></strong>
                            <span class="visually-hidden">: <fmt:message key="${s.done ? 'onboarding.doneLabel' : 'onboarding.todoLabel'}"/></span>
                            <c:if test="${not s.done}"><span class="small text-muted d-block"><fmt:message key="${s.waiting ? 'onboarding.waiting' : 'onboarding.why.'.concat(s.key)}"/></span></c:if>
                        </span>
                        <c:if test="${not s.done and not s.waiting}">
                            <a class="btn btn-sm ${checklist.nextKey == s.key ? 'btn-primary' : 'btn-soft'}" href="${ctx}${s.link}"><fmt:message key="onboarding.go.${s.key}"/></a>
                        </c:if>
                    </li>
                </c:forEach>
            </ol>
        </section>
    </c:if>

    <div class="row g-3 mb-2">
        <div class="col-6 col-md-3"><a class="stat-tile d-block text-decoration-none" href="${ctx}/seller/listings"><i class="bi bi-broadcast" aria-hidden="true"></i><div class="stat-label"><fmt:message key="sellerDash.live"/></div><div class="stat-value">${dash.liveListings}</div></a></div>
        <div class="col-6 col-md-3"><div class="stat-tile"><i class="bi bi-percent" aria-hidden="true"></i><div class="stat-label"><fmt:message key="sellerDash.toDiscount"/></div><div class="stat-value">${fn:length(dash.discountNow)}</div></div></div>
        <div class="col-6 col-md-3"><div class="stat-tile"><i class="bi bi-hourglass-split" aria-hidden="true"></i><div class="stat-label"><fmt:message key="sellerDash.holds"/></div><div class="stat-value">${dash.heldCount}</div></div></div>
        <div class="col-6 col-md-3"><a class="stat-tile d-block text-decoration-none" href="${ctx}/seller/orders"><i class="bi bi-bag-check" aria-hidden="true"></i><div class="stat-label"><fmt:message key="sellerDash.awaiting"/></div><div class="stat-value">${fn:length(dash.awaitingPickup)}</div></a></div>
    </div>

    <section class="sb-card sb-card-body mt-3 next-panel ${dash.allClear and openIssues == 0 ? 'calm' : ''}" aria-labelledby="today-h">
        <h2 class="h3" id="today-h"><fmt:message key="sellerDash.today"/></h2>
        <c:if test="${openIssues > 0}">
            <div class="action-row">
                <span><strong><fmt:message key="issue.waiting"><fmt:param value="${openIssues}"/></fmt:message></strong></span>
                <a class="btn btn-sm btn-primary" href="${ctx}/seller/issues"><fmt:message key="issue.seeAnswer"/></a>
            </div>
        </c:if>
        <c:if test="${dash.allClear and openIssues == 0}">
            <p class="text-muted mb-0"><fmt:message key="sellerDash.allClear"/></p>
        </c:if>

        <c:if test="${not empty dash.awaitingPickup}">
            <h3 class="h5 mt-3"><fmt:message key="sellerDash.confirmPickup"/></h3>
            <form method="post" action="${ctx}/seller/orders" class="d-flex gap-2 flex-wrap align-items-end" novalidate>
                <t:csrf/>
                <input type="hidden" name="action" value="confirm">
                <input type="hidden" name="back" value="/seller/dashboard">
                <div>
                    <label class="form-label" for="dash-code"><fmt:message key="sellerOrders.code"/></label>
                    <input class="form-control code-input" id="dash-code" name="code" inputmode="numeric" maxlength="6" pattern="[0-9]{6}" autocomplete="off" required>
                </div>
                <button class="btn btn-primary" type="submit"><i class="bi bi-check2-circle" aria-hidden="true"></i><fmt:message key="sellerOrders.confirm"/></button>
            </form>
        </c:if>

        <c:if test="${not empty dash.discountNow}">
            <h3 class="h5 mt-4"><fmt:message key="sellerDash.discountNow"/></h3>
            <c:forEach items="${dash.discountNow}" var="p">
                <div class="action-row">
                    <div class="min-w-0">
                        <a class="fw-semibold" href="${ctx}/seller/listing?id=${p.listing.id}"><c:out value="${p.listing.title}"/></a>
                        <div class="small text-muted">${p.listing.payablePrice} → <strong class="text-accent">${p.quote.finalPrice}</strong>
                            (<fmt:message key="listing.suggests"><fmt:param value="${p.suggestion.percent}"/></fmt:message>)</div>
                    </div>
                    <div class="d-flex gap-2 align-items-center">
                        <t:countdown end="${p.listing.batch.expiryAt}"/>
                        <form method="post" action="${ctx}/seller/listing?id=${p.listing.id}">
                            <t:csrf/>
                            <input type="hidden" name="mode" value="ACCEPT">
                            <input type="hidden" name="back" value="/seller/dashboard">
                            <button class="btn btn-sm btn-accent"><fmt:message key="sellerDash.accept"/></button>
                        </form>
                        <a class="btn btn-sm btn-soft" href="${ctx}/seller/listing?id=${p.listing.id}"><fmt:message key="sellerDash.review"/></a>
                    </div>
                </div>
            </c:forEach>
        </c:if>

        <c:if test="${not empty dash.holdsEnding}">
            <h3 class="h5 mt-4"><fmt:message key="sellerDash.holdsEnding"/></h3>
            <c:forEach items="${dash.holdsEnding}" var="o">
                <div class="action-row">
                    <div><strong><fmt:message key="order.number"><fmt:param value="${o.id.toString()}"/></fmt:message></strong>
                        <span class="small text-muted"> · <c:out value="${o.customerName}"/> · ${o.itemCount} <fmt:message key="common.qty"/></span></div>
                    <t:countdown end="${o.holdExpiresAt}"/>
                </div>
            </c:forEach>
        </c:if>

        <c:if test="${not empty dash.expiringSoon}">
            <h3 class="h5 mt-4"><fmt:message key="sellerDash.expiringSoon"/></h3>
            <c:forEach items="${dash.expiringSoon}" var="b">
                <div class="action-row">
                    <div class="min-w-0">
                        <span class="fw-semibold"><c:out value="${b.productName}"/></span>
                        <span class="small text-muted"> · <fmt:message key="product.batch"/> <c:out value="${b.batchNumber}"/> · ${b.quantity} <fmt:message key="listings.stock"/></span>
                    </div>
                    <div class="d-flex gap-2 align-items-center">
                        <t:countdown end="${b.expiryAt}"/>
                        <c:choose>
                            <c:when test="${empty b.listingId}"><a class="btn btn-sm btn-primary" href="${ctx}/seller/product?id=${b.productId}"><fmt:message key="product.publish"/></a></c:when>
                            <c:otherwise><a class="btn btn-sm btn-soft" href="${ctx}/seller/listing?id=${b.listingId}"><fmt:message key="listings.manage"/></a></c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </c:forEach>
        </c:if>
    </section>
    <section class="sb-card sb-card-body mt-4" aria-labelledby="trust-h">
        <div class="d-flex justify-content-between gap-2 mb-2"><h2 class="h5 mb-0" id="trust-h"><fmt:message key="trust.yours"/></h2>
            <a class="small" href="${ctx}/seller/issues#trust"><fmt:message key="trust.howTitle"/></a></div>
        <t:trustScore trust="${trust}" details="true"/>
    </section>
    <section class="sb-card sb-card-body mt-4 d-flex flex-wrap gap-3 align-items-center" aria-labelledby="poster-h">
        <i class="bi bi-qr-code fs-1 text-brand" aria-hidden="true"></i>
        <div class="flex-grow-1">
            <h2 class="h5 mb-1" id="poster-h"><fmt:message key="poster.cardHeading"/></h2>
            <p class="small text-muted mb-0"><fmt:message key="poster.cardText"/></p>
        </div>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/seller/poster"><i class="bi bi-qr-code-scan" aria-hidden="true"></i> <fmt:message key="poster.cardButton"/></a>
    </section>

    <t:appCard seller="true"/>
</t:page>
