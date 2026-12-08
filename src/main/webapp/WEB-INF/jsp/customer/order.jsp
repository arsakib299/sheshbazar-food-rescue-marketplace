<t:page title="order.title" active="orders">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="o" value="${order}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/customer/orders"><fmt:message key="nav.orders"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><fmt:message key="order.number"><fmt:param value="${o.id}"/></fmt:message></li>
        </ol>
    </nav>
    <div class="page-head">
        <h1><fmt:message key="order.number"><fmt:param value="${o.id}"/></fmt:message></h1>
        <t:status value="${o.status}" prefix="status.order"/>
    </div>

    <div class="row g-4">
        <div class="col-lg-7">
            <c:choose>
                <c:when test="${o.status == 'HELD'}">
                    <section class="sb-card sb-card-body next-panel" aria-labelledby="pay-h">
                        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
                            <h2 class="h4 mb-0" id="pay-h"><fmt:message key="order.choosePayment"/></h2>
                            <span class="small"><fmt:message key="order.heldFor"/> <t:countdown end="${o.holdExpiresAt}" disables="pay-btn"/></span>
                        </div>
                        <p class="small text-muted"><fmt:message key="order.heldText"/></p>
                        <c:choose>
                            <c:when test="${customer.codAllowed}">
                                <form method="post" action="${ctx}/customer/order?id=${o.id}">
                                    <t:csrf/>
                                    <input type="hidden" name="action" value="pay">
                                    <fieldset class="d-grid gap-2 mb-3">
                                        <legend class="visually-hidden"><fmt:message key="order.choosePayment"/></legend>
                                        <label class="sb-choice">
                                            <input class="form-check-input" type="radio" name="payment" value="CASH_ON_PICKUP" checked>
                                            <span><strong><i class="bi bi-cash-coin" aria-hidden="true"></i> <fmt:message key="payment.CASH_ON_PICKUP"/></strong>
                                                <span class="d-block small text-muted"><fmt:message key="payment.codText"/></span></span>
                                        </label>
                                    </fieldset>
                                    <button type="submit" class="btn btn-primary btn-lg w-100" id="pay-btn"><fmt:message key="order.confirm"/></button>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <div class="alert alert-warning" role="status"><i class="bi bi-slash-circle" aria-hidden="true"></i>
                                    <div><fmt:message key="payment.codBlocked"/></div></div>
                            </c:otherwise>
                        </c:choose>
                        <c:if test="${cancellable}">
                            <div class="cancel-box mt-3 pt-3 border-top">
                                <p class="small text-muted mb-2"><fmt:message key="order.cancelHeld"/></p>
                                <form method="post" action="${ctx}/customer/order?id=${o.id}" data-confirm="<fmt:message key='order.cancelConfirm'/>">
                                    <t:csrf/>
                                    <input type="hidden" name="action" value="cancel">
                                    <button class="btn btn-outline-danger w-100" type="submit" id="cancel-btn"><i class="bi bi-x-circle" aria-hidden="true"></i><fmt:message key="order.cancel"/></button>
                                </form>
                            </div>
                        </c:if>
                    </section>
                </c:when>
                <c:when test="${o.status == 'CONFIRMED'}">
                    <section class="sb-card sb-card-body text-center" aria-labelledby="code-h">
                        <h2 class="h5" id="code-h"><fmt:message key="order.showCode"/></h2>
                        <p class="mb-2"><span class="visually-hidden"><fmt:message key="order.codeAria"/></span><span class="pickup-code">${o.pickupCode}</span></p>
                        <p class="small text-muted mb-0"><fmt:message key="order.codeText"/></p>
                    </section>
                    <section class="sb-card sb-card-body mt-3 cancel-box" aria-labelledby="cancel-h">
                        <h2 class="h6" id="cancel-h"><i class="bi bi-arrow-counterclockwise" aria-hidden="true"></i> <fmt:message key="listingPage.cancellation"/></h2>
                        <c:choose>
                            <c:when test="${cancellable}">
                                <p class="small mb-2"><fmt:message key="order.cancelUntil"><fmt:param value="${sb:dateTime(o.pickupWindow.start)}"/></fmt:message></p>
                                <form method="post" action="${ctx}/customer/order?id=${o.id}" data-confirm="<fmt:message key='order.cancelConfirm'/>">
                                    <t:csrf/>
                                    <input type="hidden" name="action" value="cancel">
                                    <button class="btn btn-outline-danger w-100" type="submit" id="cancel-btn"><i class="bi bi-x-circle" aria-hidden="true"></i><fmt:message key="order.cancel"/></button>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <p class="small text-muted mb-0" id="cancel-closed"><fmt:message key="order.cancelClosed"><fmt:param value="${sb:dateTime(o.pickupWindow.start)}"/></fmt:message></p>
                            </c:otherwise>
                        </c:choose>
                    </section>
                </c:when>
                <c:when test="${o.status == 'COMPLETED'}">
                    <div class="alert alert-success"><i class="bi bi-check-circle" aria-hidden="true"></i>
                        <div><fmt:message key="order.completedText"><fmt:param value="${o.savings}"/></fmt:message></div></div>
                    <c:choose>
                        <c:when test="${not empty review}">
                            <section class="sb-card sb-card-body" aria-labelledby="rev-h">
                                <h2 class="h6" id="rev-h"><fmt:message key="review.yours"/></h2>
                                <t:stars value="${review.rating}"/>
                                <c:if test="${not empty review.comment}"><p class="small mb-0 mt-1"><c:out value="${review.comment}"/></p></c:if>
                            </section>
                        </c:when>
                        <c:when test="${canReview}">
                            <section class="sb-card sb-card-body" aria-labelledby="rev-h">
                                <h2 class="h5" id="rev-h"><i class="bi bi-star text-accent" aria-hidden="true"></i> <fmt:message key="review.heading"><fmt:param value="${sb:arg(o.shopName)}"/></fmt:message></h2>
                                <form method="post" action="${ctx}/customer/order?id=${o.id}">
                                    <t:csrf/>
                                    <input type="hidden" name="action" value="review">
                                    <fieldset class="star-input mb-2">
                                        <legend class="small fw-semibold mb-1"><fmt:message key="review.rating"/></legend>
                                        <c:forEach begin="1" end="5" var="n">
                                            <input type="radio" class="btn-check" name="rating" id="r${n}" value="${n}" required>
                                            <label class="btn btn-sm btn-outline-warning" for="r${n}">${n} <i class="bi bi-star-fill" aria-hidden="true"></i></label>
                                        </c:forEach>
                                    </fieldset>
                                    <label class="form-label small fw-semibold" for="f-comment"><fmt:message key="review.comment"/></label>
                                    <textarea class="form-control mb-2" id="f-comment" name="comment" rows="2" maxlength="300"></textarea>
                                    <button type="submit" class="btn btn-primary"><fmt:message key="review.submit"/></button>
                                </form>
                            </section>
                        </c:when>
                    </c:choose>
                </c:when>
                <c:otherwise>
                    <div class="alert alert-info"><i class="bi bi-info-circle" aria-hidden="true"></i>
                        <div><fmt:message key="order.closed.${o.status}"/></div></div>
                </c:otherwise>
            </c:choose>

            <section class="sb-card mt-4" aria-labelledby="items-h">
                <div class="sb-card-body pb-2"><h2 class="h5 mb-0" id="items-h"><fmt:message key="order.items"/></h2></div>
                <ul class="list-unstyled mb-0">
                    <c:forEach items="${o.items}" var="i">
                        <li class="sb-card-body border-top py-2 d-flex justify-content-between align-items-center gap-2">
                            <span class="prod-line"><t:thumb productId="${i.imageProductId}" version="${i.imageVersion}"/>
                                <span>${i.quantity} × <c:out value="${i.title}"/>
                                <span class="d-block small text-muted">${i.unitPrice}<c:if test="${i.discountPercent > 0}"> <span class="price-was"><span class="visually-hidden"><fmt:message key="deal.was"/></span>${i.originalUnitPrice}</span> · <fmt:message key="deal.off"><fmt:param value="${i.discountPercent}"/></fmt:message></c:if></span></span></span>
                            <strong>${i.lineTotal}</strong>
                        </li>
                    </c:forEach>
                    <c:if test="${not o.savings.zero}">
                        <li class="sb-card-body border-top py-2 d-flex justify-content-between"><span><fmt:message key="cart.regular"/></span><span class="price-was">${o.originalTotal}</span></li>
                        <li class="sb-card-body border-top py-2 d-flex justify-content-between text-accent"><span><fmt:message key="cart.youSave"/></span><strong>${o.savings}</strong></li>
                    </c:if>
                    <li class="sb-card-body border-top py-2 d-flex justify-content-between fs-5"><span><fmt:message key="common.total"/></span><strong>${o.total}</strong></li>
                </ul>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="sb-card sb-card-body">
                <h2 class="h5"><i class="bi bi-shop text-brand" aria-hidden="true"></i> <c:out value="${o.shopName}"/></h2>
                <dl class="dl-tight mb-0">
                    <dt><fmt:message key="listingPage.address"/></dt><dd><c:out value="${o.shopAddress}"/></dd>
                    <dt><fmt:message key="listingPage.pickup"/></dt><dd>${sb:pickupWindow(o.pickupWindow)}</dd>
                    <c:if test="${not empty o.paymentType}">
                        <dt><fmt:message key="order.payment"/></dt>
                        <dd><fmt:message key="payment.${o.paymentType}"/> · <t:status value="${o.paymentStatus}" prefix="status.payment"/>
                            <c:if test="${not empty o.paymentRef}"><span class="small text-muted d-block"><c:out value="${o.paymentRef}"/></span></c:if></dd>
                    </c:if>
                    <dt><fmt:message key="order.placed"/></dt><dd>${sb:dateTime(o.createdAt)}</dd>
                </dl>
            </section>
        </div>
    </div>
</t:page>
