<t:page title="earnings.title" active="earnings">
    <c:set var="monthLabel" value="${sb:month(st.month, lang)}"/>
    <div class="page-head flex-wrap gap-2">
        <div>
            <h1 class="mb-1"><fmt:message key="earnings.heading"/></h1>
            <p class="text-muted mb-0"><fmt:message key="earnings.sub"><fmt:param value="${st.currentPercent}"/></fmt:message></p>
        </div>
        <t:monthPicker action="/seller/earnings" months="${st.months}" selected="${st.month}"/>
    </div>

    <div class="row g-3">
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-bag-check" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="earnings.sales"/></div><div class="stat-value">${st.gross}</div>
            <div class="small text-muted"><fmt:message key="revenue.ordersCount"><fmt:param value="${st.lines.size()}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-percent" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="earnings.commission"/></div><div class="stat-value">${st.commission}</div></div></div>
        <div class="col-12 col-lg-6"><div class="stat-tile"><i class="bi bi-wallet2" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="earnings.net"><fmt:param value="${monthLabel}"/></fmt:message></div><div class="stat-value">${st.net}</div></div></div>
    </div>

    <section class="sb-card sb-card-body mt-4" aria-labelledby="settle-h">
        <h2 class="h5" id="settle-h"><i class="bi bi-arrow-left-right text-brand" aria-hidden="true"></i> <fmt:message key="earnings.settlementHeading"><fmt:param value="${monthLabel}"/></fmt:message></h2>
        <c:set var="s" value="${st.settlement}"/>
        <div class="row g-3">
            <div class="col-md-6">
                <div class="fw-semibold"><i class="bi bi-phone" aria-hidden="true"></i> <fmt:message key="payment.SIMULATED_ONLINE"/></div>
                <p class="small mb-1"><fmt:message key="earnings.onlineLine"><fmt:param value="${s.onlineCollected}"/><fmt:param value="${s.onlineCommission}"/><fmt:param value="${s.payoutForOnline}"/></fmt:message></p>
            </div>
            <div class="col-md-6">
                <div class="fw-semibold"><i class="bi bi-cash-coin" aria-hidden="true"></i> <fmt:message key="payment.CASH_ON_PICKUP"/></div>
                <p class="small mb-1"><fmt:message key="earnings.cashLine"><fmt:param value="${s.cashCollected}"/><fmt:param value="${s.cashCommissionDue}"/></fmt:message></p>
            </div>
        </div>
        <div class="mt-2"><strong><fmt:message key="earnings.balance"/></strong> <t:settlementLine s="${s}" viewer="seller"/></div>
        <p class="small text-muted mt-2 mb-0"><fmt:message key="earnings.demoNote"/></p>
    </section>

    <section class="mt-4" aria-labelledby="orders-h">
        <h2 class="h5" id="orders-h"><fmt:message key="earnings.ordersHeading"><fmt:param value="${monthLabel}"/></fmt:message></h2>
        <c:choose>
            <c:when test="${empty st.lines}"><t:empty icon="receipt" title="earnings.noOrders"/></c:when>
            <c:otherwise>
                <div class="sb-card">
                    <div class="table-responsive">
                        <table class="table sb-table">
                            <caption class="visually-hidden"><fmt:message key="earnings.ordersHeading"><fmt:param value="${monthLabel}"/></fmt:message></caption>
                            <thead><tr>
                                <th scope="col"><fmt:message key="sellerOrders.order"/></th>
                                <th scope="col"><fmt:message key="common.date"/></th>
                                <th scope="col"><fmt:message key="order.payment"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.sales"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.commission"/></th>
                                <th scope="col" class="text-end"><fmt:message key="earnings.youGet"/></th>
                            </tr></thead>
                            <tbody>
                            <c:forEach items="${st.lines}" var="l">
                                <tr>
                                    <td>#${l.orderId}</td>
                                    <td class="small nowrap">${sb:dateTime(l.completedAt)}</td>
                                    <td class="small"><fmt:message key="payment.${l.payment}"/></td>
                                    <td class="text-end nowrap">${l.total}</td>
                                    <td class="text-end nowrap">
                                        <c:choose>
                                            <c:when test="${l.beforeCommission}"><span class="small text-muted"><fmt:message key="earnings.beforeCommission"/></span></c:when>
                                            <c:otherwise>${l.commission} <span class="small text-muted">(${l.rate}%)</span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="text-end nowrap fw-semibold">${l.net}</td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</t:page>
