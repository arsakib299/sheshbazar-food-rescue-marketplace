<t:page title="listing.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="l" value="${detail.listing}"/>
    <c:set var="sug" value="${detail.suggestion}"/>
    <c:set var="open" value="${l.status == 'ACTIVE' or l.status == 'PAUSED'}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/seller/listings"><fmt:message key="listings.heading"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${l.title}"/></li>
        </ol>
    </nav>
    <div class="page-head">
        <div class="prod-line">
            <t:thumb productId="${l.imageProductId}" version="${l.imageVersion}" size="lg"/>
            <div>
            <h1><c:out value="${l.title}"/></h1>
            <p class="text-muted mb-0">
                <c:choose>
                    <c:when test="${l.rescueBox}"><fmt:message key="deal.box"/></c:when>
                    <c:otherwise><fmt:message key="product.batch"/> <c:out value="${l.batch.batchNumber}"/> · <fmt:message key="product.expires"/> ${sb:fullDateTime(l.batch.expiryAt)}</c:otherwise>
                </c:choose>
            </p>
            </div>
        </div>
        <div class="d-flex gap-2 align-items-center"><t:status value="${l.status}" prefix="status.listing"/>
            <c:if test="${open}"><t:countdown end="${l.endsAt}"/></c:if></div>
    </div>
    <c:if test="${l.reportCount > 0}">
        <div class="alert alert-warning"><i class="bi bi-flag" aria-hidden="true"></i>
            <div><fmt:message key="listing.reportedNote"><fmt:param value="${l.reportCount}"/></fmt:message></div></div>
    </c:if>

    <div class="row g-4">
        <div class="col-lg-7">
            <section class="sb-card sb-card-body" aria-labelledby="price-h">
                <h2 class="h4" id="price-h"><fmt:message key="listing.priceNow"/></h2>
                <div class="row g-3 text-center">
                    <div class="col-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="${l.rescueBox ? 'box.value' : 'listing.regular'}"/></div><div class="stat-value fs-5">${l.originalPrice}</div></div></div>
                    <div class="col-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="listing.customerPays"/></div><div class="stat-value fs-5 text-brand">${l.payablePrice}</div></div></div>
                    <div class="col-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="listings.stock"/></div><div class="stat-value fs-5">${l.stock}</div></div></div>
                </div>
                <c:if test="${not l.rescueBox}">
                    <p class="small text-muted mt-3 mb-0"><fmt:message key="listing.floorNote"><fmt:param value="${l.floorPrice}"/></fmt:message>
                        <c:if test="${l.floorApplied}"> <strong class="text-accent"><fmt:message key="listing.floorActive"/></strong></c:if></p>
                </c:if>
            </section>

            <c:if test="${not l.rescueBox and open}">
                <section class="sb-card sb-card-body mt-4 next-panel" aria-labelledby="disc-h">
                    <h2 class="h4" id="disc-h"><fmt:message key="listing.discountHeading"/></h2>
                    <c:choose>
                        <c:when test="${sug.present}">
                            <div class="sb-promo mb-3">
                                <i class="bi bi-tag" aria-hidden="true"></i>
                                <div>
                                    <strong><fmt:message key="listing.suggests"><fmt:param value="${sug.percent}"/></fmt:message></strong>
                                    <div class="small"><fmt:message key="listing.suggestReason"><fmt:param value="${sb:duration(l.batch.remainingAt(now))}"/></fmt:message>
                                        <c:if test="${sug.stockPressureApplied}"> <fmt:message key="listing.pressure"/></c:if></div>
                                    <div class="small"><fmt:message key="listing.suggestPrice"><fmt:param value="${detail.suggestedQuote.finalPrice}"/></fmt:message></div>
                                </div>
                            </div>
                        </c:when>
                        <c:otherwise><p class="text-muted"><fmt:message key="listing.noSuggestion"/></p></c:otherwise>
                    </c:choose>
                    <form method="post" action="${ctx}/seller/listing?id=${l.id}" id="discount-form" novalidate
                          data-original="${l.originalPrice.amount}" data-floor="${l.floorPrice.amount}" data-stock="${l.stock}"
                          data-suggested="${sug.present ? sug.percent : 0}">
                        <t:csrf/>
                        <input type="hidden" name="action" value="discount">
                        <c:set var="m" value="${not empty form.mode ? form.mode : (sug.present ? 'ACCEPT' : 'PERCENT')}"/>
                        <fieldset class="d-grid gap-2 mb-3">
                            <legend class="form-label"><fmt:message key="listing.yourDecision"/></legend>
                            <c:if test="${sug.present}">
                                <label class="sb-choice"><input class="form-check-input" type="radio" name="mode" value="ACCEPT" ${m == 'ACCEPT' ? 'checked' : ''}>
                                    <span><strong><fmt:message key="listing.accept"><fmt:param value="${sug.percent}"/></fmt:message></strong></span></label>
                            </c:if>
                            <label class="sb-choice"><input class="form-check-input" type="radio" name="mode" value="PERCENT" ${m == 'PERCENT' ? 'checked' : ''}>
                                <span class="flex-grow-1"><strong><fmt:message key="${sug.present ? 'listing.modify' : 'listing.customPercent'}"/></strong>
                                    <span class="d-flex align-items-center gap-2 mt-1">
                                        <input class="form-control input-narrow ${not empty errors.percent ? 'is-invalid' : ''}" type="number" name="percent" min="1" max="90"
                                               inputmode="numeric" value="<c:out value='${not empty form.percent ? form.percent : (sug.present ? sug.percent : l.discountPercent > 0 ? l.discountPercent : 20)}'/>"
                                               aria-label="<fmt:message key='listing.percentLabel'/>"> %</span>
                                    <t:fieldError name="percent"/></span></label>
                            <label class="sb-choice"><input class="form-check-input" type="radio" name="mode" value="FIXED" ${m == 'FIXED' ? 'checked' : ''}>
                                <span class="flex-grow-1"><strong><fmt:message key="listing.fixed"/></strong>
                                    <span class="d-flex align-items-center gap-2 mt-1">৳
                                        <input class="form-control input-mid ${not empty errors.amount ? 'is-invalid' : ''}" type="number" name="amount" min="1" step="0.01"
                                               inputmode="decimal" value="<c:out value='${not empty form.amount ? form.amount : 10}'/>" aria-label="<fmt:message key='listing.amountLabel'/>"></span>
                                    <t:fieldError name="amount"/></span></label>
                            <c:if test="${sug.present}">
                                <label class="sb-choice"><input class="form-check-input" type="radio" name="mode" value="REJECT" ${m == 'REJECT' ? 'checked' : ''}>
                                    <span><strong><fmt:message key="listing.reject"/></strong><span class="d-block small text-muted"><fmt:message key="listing.rejectHint"/></span></span></label>
                            </c:if>
                            <c:if test="${l.discountPercent > 0}">
                                <label class="sb-choice"><input class="form-check-input" type="radio" name="mode" value="NONE" ${m == 'NONE' ? 'checked' : ''}>
                                    <span><strong><fmt:message key="listing.removeDiscount"/></strong></span></label>
                            </c:if>
                        </fieldset>
                        <div class="bg-brand-soft rounded-3 p-3 mb-3" aria-live="polite">
                            <div class="fw-semibold mb-1"><fmt:message key="listing.preview"/></div>
                            <div class="row small g-2">
                                <div class="col-6"><fmt:message key="listing.newPrice"/>: <strong id="pv-price">${l.payablePrice}</strong> (<span id="pv-pct">${l.discountPercent}%</span>)</div>
                                <div class="col-6"><fmt:message key="listing.earnUnit"/>: <strong id="pv-unit">${l.payablePrice}</strong></div>
                                <div class="col-12"><fmt:message key="listing.earnAll"><fmt:param value="${l.stock}"/></fmt:message>: <strong id="pv-total">${l.payablePrice}</strong></div>
                                <div class="col-12 text-accent" id="pv-floor" hidden><i class="bi bi-shield-check" aria-hidden="true"></i> <fmt:message key="listing.floorStops"/></div>
                            </div>
                        </div>
                        <p class="small text-muted"><i class="bi bi-person-check" aria-hidden="true"></i> <fmt:message key="listing.consent"/></p>
                        <button type="submit" class="btn btn-accent w-100"><fmt:message key="listing.saveDecision"/></button>
                    </form>
                </section>
            </c:if>

            <c:if test="${not empty detail.history}">
                <section class="sb-card mt-4" aria-labelledby="hist-h">
                    <div class="sb-card-body pb-2"><h2 class="h5 mb-0" id="hist-h"><fmt:message key="listing.history"/></h2></div>
                    <ul class="list-unstyled mb-0 small">
                        <c:forEach items="${detail.history}" var="h">
                            <li class="sb-card-body border-top py-2">
                                <strong><fmt:message key="discountDecision.${h.decision}"/></strong>
                                <c:choose>
                                    <c:when test="${h.type == 'PERCENT'}"> · ${h.value.intValue()}%</c:when>
                                    <c:when test="${h.type == 'FIXED'}"> · ৳${h.value.stripTrailingZeros().toPlainString()}</c:when>
                                </c:choose>
                                <c:if test="${not empty h.suggestedPercent}"><span class="text-muted"> (<fmt:message key="listing.suggestedWas"><fmt:param value="${h.suggestedPercent}"/></fmt:message>)</span></c:if>
                                <span class="text-muted"> · ${sb:dateTime(h.decidedAt)}</span>
                            </li>
                        </c:forEach>
                    </ul>
                </section>
            </c:if>
        </div>

        <div class="col-lg-5">
            <c:if test="${open}">
                <section class="sb-card sb-card-body" aria-labelledby="win-h">
                    <h2 class="h5" id="win-h"><i class="bi bi-clock text-brand" aria-hidden="true"></i> <fmt:message key="listing.pickupWindow"/></h2>
                    <p class="small text-muted mb-2">${sb:pickupWindow(l.pickupWindow)}</p>
                    <form method="post" action="${ctx}/seller/listing?id=${l.id}" novalidate>
                        <t:csrf/>
                        <input type="hidden" name="action" value="window">
                        <c:set var="winFailed" value="${failedAction == 'window'}"/>
                        <t:field name="pickupStart" label="product.pickupStart" type="datetime-local" required="true" noErrors="${not winFailed}"
                                 value="${winFailed ? form.pickupStart : sb:inputValue(l.pickupWindow.start)}"/>
                        <t:field name="pickupEnd" label="product.pickupEnd" type="datetime-local" required="true" noErrors="${not winFailed}"
                                 value="${winFailed ? form.pickupEnd : sb:inputValue(l.pickupWindow.end)}"/>
                        <button type="submit" class="btn btn-outline-primary w-100"><fmt:message key="listing.saveWindow"/></button>
                    </form>
                    <p class="small text-muted mt-3 mb-0"><i class="bi bi-shield-check" aria-hidden="true"></i>
                        <fmt:message key="listing.sellUntil"><fmt:param value="${sb:dateTime(l.expiryWindow.sellUntil)}"/></fmt:message></p>
                </section>
                <section class="sb-card sb-card-body mt-4">
                    <h2 class="h5"><fmt:message key="listing.visibility"/></h2>
                    <div class="d-grid gap-2">
                        <form method="post" action="${ctx}/seller/listings">
                            <t:csrf/>
                            <input type="hidden" name="listingId" value="${l.id}">
                            <input type="hidden" name="back" value="/seller/listing?id=${l.id}">
                            <c:choose>
                                <c:when test="${l.status == 'ACTIVE'}"><button class="btn btn-outline-primary w-100" name="action" value="pause"><i class="bi bi-pause" aria-hidden="true"></i><fmt:message key="listing.pause"/></button></c:when>
                                <c:otherwise><button class="btn btn-primary w-100" name="action" value="resume"><i class="bi bi-play" aria-hidden="true"></i><fmt:message key="listing.resume"/></button></c:otherwise>
                            </c:choose>
                        </form>
                        <form method="post" action="${ctx}/seller/listings" data-confirm="<fmt:message key='listing.removeConfirm'/>">
                            <t:csrf/>
                            <input type="hidden" name="listingId" value="${l.id}">
                            <button class="btn btn-link text-danger w-100" name="action" value="remove"><fmt:message key="listing.remove"/></button>
                        </form>
                    </div>
                </section>
            </c:if>
            <c:if test="${donate.possible}">
                <section class="sb-card sb-card-body ${open ? 'mt-4' : 'mb-4'}" aria-labelledby="donate-h">
                    <h2 class="h5" id="donate-h"><fmt:message key="donate.cardHeading"/></h2>
                    <p class="small text-muted"><fmt:message key="donate.cardText"/></p>
                    <a class="btn btn-outline-primary w-100" href="${ctx}/seller/donate?listing=${l.id}"><fmt:message key="donate.cardButton"/></a>
                </section>
            </c:if>
            <c:if test="${not open and not l.rescueBox}">
                <section class="sb-card sb-card-body">
                    <h2 class="h5"><fmt:message key="listing.ended"/></h2>
                    <p class="small text-muted"><fmt:message key="listing.relistHint"/></p>
                    <a class="btn btn-primary w-100" href="${ctx}/seller/relist?id=${l.id}"><i class="bi bi-arrow-repeat" aria-hidden="true"></i><fmt:message key="listing.relist"/></a>
                </section>
            </c:if>
        </div>
    </div>
</t:page>
