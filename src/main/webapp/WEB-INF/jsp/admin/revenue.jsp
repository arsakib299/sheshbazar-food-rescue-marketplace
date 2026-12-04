<t:page title="revenue.title" active="revenue">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="monthLabel" value="${sb:month(rev.month, lang)}"/>
    <div class="page-head flex-wrap gap-2">
        <div>
            <h1 class="mb-1"><fmt:message key="revenue.heading"/></h1>
            <p class="text-muted mb-0"><fmt:message key="revenue.sub"/></p>
        </div>
        <t:monthPicker action="/admin/revenue" months="${rev.months}" selected="${rev.month}"/>
    </div>

    <div class="row g-3">
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-calendar-day" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="revenue.today"/></div><div class="stat-value">${rev.today.commission}</div>
            <div class="small text-muted"><fmt:message key="revenue.ordersCount"><fmt:param value="${rev.today.orders}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-calendar-month" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="revenue.inMonth"><fmt:param value="${monthLabel}"/></fmt:message></div><div class="stat-value">${rev.monthTotal.commission}</div>
            <div class="small text-muted"><fmt:message key="revenue.ordersCount"><fmt:param value="${rev.monthTotal.orders}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-graph-up-arrow" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="revenue.salesInMonth"/></div><div class="stat-value">${rev.monthTotal.gross}</div>
            <div class="small text-muted"><fmt:message key="revenue.sellersKeep"><fmt:param value="${rev.monthTotal.net}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-safe" aria-hidden="true"></i>
            <div class="stat-label"><fmt:message key="revenue.allTime"/></div><div class="stat-value">${rev.allTime.commission}</div>
            <div class="small text-muted"><fmt:message key="revenue.ordersCount"><fmt:param value="${rev.allTime.orders}"/></fmt:message></div></div></div>
    </div>

    <div class="row g-4 mt-1">
        <div class="col-lg-5">
            <section class="sb-card sb-card-body h-100" aria-labelledby="rate-h">
                <h2 class="h5" id="rate-h"><i class="bi bi-percent text-brand" aria-hidden="true"></i> <fmt:message key="revenue.rateHeading"/></h2>
                <p class="display-6 fw-bold mb-1">${rev.percent}%</p>
                <p class="small text-muted"><fmt:message key="revenue.rateExplain"/></p>
                <form method="post" action="${ctx}/admin/revenue" class="d-flex gap-2 align-items-end flex-wrap" novalidate>
                    <t:csrf/>
                    <div>
                        <label class="form-label small fw-semibold" for="f-percent"><fmt:message key="revenue.newRate"/></label>
                        <div class="input-group input-group-sm">
                            <input class="form-control input-narrow" id="f-percent" name="percent" type="number" min="0" max="30" step="0.5" value="${rev.percent}" required>
                            <span class="input-group-text">%</span>
                        </div>
                    </div>
                    <button type="submit" class="btn btn-sm btn-primary"><fmt:message key="revenue.saveRate"/></button>
                </form>
                <p class="small text-muted mt-2 mb-0"><fmt:message key="revenue.rateHint"/></p>
            </section>
        </div>
        <div class="col-lg-7">
            <section class="sb-card sb-card-body h-100" aria-labelledby="settle-h">
                <h2 class="h5" id="settle-h"><i class="bi bi-cash-stack text-brand" aria-hidden="true"></i> <fmt:message key="revenue.settlementHeading"><fmt:param value="${monthLabel}"/></fmt:message></h2>
                <dl class="row dl-tight mb-2">
                    <dt class="col-8 fw-normal"><fmt:message key="revenue.commissionMonth"/></dt><dd class="col-4 text-end">${rev.monthTotal.commission}</dd>
                    <dt class="col-8 fw-normal"><fmt:message key="revenue.received"/></dt><dd class="col-4 text-end text-success fw-semibold">${rev.received}</dd>
                    <dt class="col-8"><fmt:message key="revenue.outstanding"/></dt><dd class="col-4 text-end fw-bold">${rev.outstanding}</dd>
                </dl>
                <p class="small text-muted mb-0"><fmt:message key="revenue.settlementExplain"/></p>
            </section>
        </div>
    </div>

    <section class="mt-4" aria-labelledby="shops-h">
        <h2 class="h5" id="shops-h"><fmt:message key="revenue.byShop"><fmt:param value="${monthLabel}"/></fmt:message></h2>
        <c:choose>
            <c:when test="${empty rev.shops}"><t:empty icon="receipt" title="revenue.noOrders"/></c:when>
            <c:otherwise>
                <div class="sb-card">
                    <div class="table-responsive">
                        <table class="table sb-table">
                            <caption class="visually-hidden"><fmt:message key="revenue.byShop"><fmt:param value="${monthLabel}"/></fmt:message></caption>
                            <thead><tr>
                                <th scope="col"><fmt:message key="field.shopName"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.orders"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.sales"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.commission"/></th>
                                <th scope="col" class="text-end"><fmt:message key="revenue.sellerNet"/></th>
                                <th scope="col"><fmt:message key="revenue.payment"/></th>
                            </tr></thead>
                            <tbody>
                            <c:forEach items="${rev.shops}" var="row">
                                <tr>
                                    <td><c:out value="${row.sums.shopName}"/></td>
                                    <td class="text-end">${row.sums.orders}</td>
                                    <td class="text-end nowrap">${row.sums.gross}</td>
                                    <td class="text-end nowrap fw-semibold">${row.sums.commission}</td>
                                    <td class="text-end nowrap">${row.sums.net}</td>
                                    <td class="small">
                                        <c:if test="${not empty row.paid}">
                                            <span class="sb-badge tone-success mb-1"><i class="bi bi-check2-circle" aria-hidden="true"></i>
                                                <fmt:message key="revenue.paidOn"><fmt:param value="${row.paid.amount}"/><fmt:param value="${sb:dateTime(row.paid.paidAt)}"/></fmt:message></span>
                                            <c:if test="${not empty row.paid.note}"><div class="text-muted"><c:out value="${row.paid.note}"/></div></c:if>
                                        </c:if>
                                        <c:if test="${not row.due.zero}">
                                            <div class="fw-semibold mb-1"><fmt:message key="revenue.dueAmount"><fmt:param value="${row.due}"/></fmt:message></div>
                                            <form method="post" action="${ctx}/admin/revenue" class="d-flex gap-1 align-items-center"
                                                  data-confirm="<fmt:message key='revenue.paidConfirm'><fmt:param value='${row.sums.commission}'/><fmt:param value='${row.sums.shopName}'/></fmt:message>">
                                                <t:csrf/>
                                                <input type="hidden" name="action" value="paid">
                                                <input type="hidden" name="shopId" value="${row.sums.shopId}">
                                                <input type="hidden" name="month" value="${rev.month}">
                                                <label class="visually-hidden" for="f-note-${row.sums.shopId}"><fmt:message key="revenue.note"/></label>
                                                <input class="form-control form-control-sm" id="f-note-${row.sums.shopId}" name="note" maxlength="200" placeholder="<fmt:message key='revenue.note'/>">
                                                <button type="submit" class="btn btn-sm btn-success nowrap"><fmt:message key="revenue.markPaid"/></button>
                                            </form>
                                        </c:if>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
        <p class="small text-muted mt-2"><fmt:message key="revenue.beforeNote"/></p>
    </section>
</t:page>
