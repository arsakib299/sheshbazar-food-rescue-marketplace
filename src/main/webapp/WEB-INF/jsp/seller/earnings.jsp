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

    <section class="sb-card sb-card-body mt-4" aria-labelledby="due-h">
        <h2 class="h5" id="due-h"><i class="bi bi-receipt text-brand" aria-hidden="true"></i> <fmt:message key="earnings.dueHeading"><fmt:param value="${monthLabel}"/></fmt:message></h2>
        <c:choose>
            <c:when test="${st.commission.zero}">
                <p class="mb-0"><fmt:message key="earnings.nothingDue"/></p>
            </c:when>
            <c:when test="${st.due.zero}">
                <p class="mb-0"><span class="sb-badge tone-success"><i class="bi bi-check2-circle" aria-hidden="true"></i>
                    <fmt:message key="earnings.paid"><fmt:param value="${st.paid.amount}"/><fmt:param value="${sb:dateTime(st.paid.paidAt)}"/></fmt:message></span></p>
            </c:when>
            <c:otherwise>
                <p class="fs-4 fw-bold mb-1">${st.due}</p>
                <c:if test="${not empty st.paid}">
                    <p class="small text-muted mb-1"><fmt:message key="earnings.partlyPaid"><fmt:param value="${st.paid.amount}"/></fmt:message></p>
                </c:if>
                <p class="mb-1"><fmt:message key="${st.currentMonth ? 'earnings.dueSoFar' : 'earnings.dueNow'}"/></p>
                <c:if test="${not empty supportEmail}">
                    <p class="small mb-0"><i class="bi bi-envelope" aria-hidden="true"></i> <fmt:message key="earnings.contact"/>
                        <a href="mailto:<c:out value='${supportEmail}'/>?subject=<c:out value='Commission ${st.month}'/>"><c:out value="${supportEmail}"/></a></p>
                </c:if>
            </c:otherwise>
        </c:choose>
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
                                <th scope="col" class="text-end"><fmt:message key="revenue.sales"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.commission"/></th>
                                <th scope="col" class="text-end"><fmt:message key="earnings.youGet"/></th>
                            </tr></thead>
                            <tbody>
                            <c:forEach items="${st.lines}" var="l">
                                <tr>
                                    <td>#${l.orderId}</td>
                                    <td class="small nowrap">${sb:dateTime(l.completedAt)}</td>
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
