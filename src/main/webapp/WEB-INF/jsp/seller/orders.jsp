<t:page title="sellerOrders.title" active="sorders">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><fmt:message key="sellerOrders.heading"/></h1>
        <a class="btn btn-soft" href="${ctx}/seller/issues"><fmt:message key="issues.title"/></a></div>

    <section class="sb-card sb-card-body next-panel mb-4" aria-labelledby="code-h">
        <h2 class="h4" id="code-h"><fmt:message key="sellerDash.confirmPickup"/></h2>
        <form method="post" action="${ctx}/seller/orders" class="d-flex gap-2 flex-wrap align-items-end" novalidate>
            <t:csrf/>
            <input type="hidden" name="action" value="confirm">
            <div>
                <label class="form-label" for="code"><fmt:message key="sellerOrders.code"/></label>
                <input class="form-control code-input" id="code" name="code" inputmode="numeric" maxlength="6" pattern="[0-9]{6}" autocomplete="off" required autofocus>
            </div>
            <button class="btn btn-primary btn-lg" type="submit"><i class="bi bi-check2-circle" aria-hidden="true"></i><fmt:message key="sellerOrders.confirm"/></button>
        </form>
        <p class="small text-muted mt-2 mb-0"><fmt:message key="sellerOrders.codeHint"/></p>
    </section>

    <nav class="sb-chips mb-3" aria-label="<fmt:message key='common.filter'/>">
        <a class="sb-chip ${empty status ? 'active' : ''}" href="${ctx}/seller/orders"><fmt:message key="common.all"/></a>
        <c:forEach items="${statuses}" var="st">
            <a class="sb-chip ${status == st ? 'active' : ''}" href="${ctx}/seller/orders?status=${st}"><fmt:message key="status.order.${st}"/></a>
        </c:forEach>
    </nav>
    <c:choose>
        <c:when test="${empty orders}"><t:empty icon="bag-check" title="sellerOrders.emptyTitle" text="sellerOrders.emptyText"/></c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="sellerOrders.heading"/></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="sellerOrders.order"/></th>
                            <th scope="col"><fmt:message key="order.items"/></th>
                            <th scope="col"><fmt:message key="listingPage.pickup"/></th>
                            <th scope="col"><fmt:message key="common.total"/></th>
                            <th scope="col"><fmt:message key="common.status"/></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${orders}" var="o">
                            <tr>
                                <td><strong>#${o.id}</strong><div class="small text-muted"><c:out value="${o.customerName}"/></div></td>
                                <td class="small"><c:forEach items="${o.items}" var="i" varStatus="s"><div class="prod-line ${s.last ? '' : 'mb-1'}"><t:thumb productId="${i.imageProductId}" version="${i.imageVersion}" size="sm"/><span>${i.quantity} × <c:out value="${i.title}"/></span></div></c:forEach></td>
                                <td class="small"><span class="text-nowrap">${sb:dateTime(o.pickupWindow.start)} –</span> <span class="text-nowrap">${sb:pickupEnd(o.pickupWindow)}</span></td>
                                <td class="nowrap"><strong>${o.total}</strong>
                                    <c:if test="${not empty o.paymentStatus}"><div><t:status value="${o.paymentStatus}" prefix="status.payment"/></div></c:if></td>
                                <td><t:status value="${o.status}" prefix="status.order"/>
                                    <c:if test="${o.status == 'HELD'}"><div class="mt-1"><t:countdown end="${o.holdExpiresAt}"/></div></c:if>
                                    <%-- The no-show action sits under the status so it stays visible on tablets and phones. --%>
                                    <c:if test="${o.status == 'CONFIRMED' and o.pickupWindow.hasEnded(now)}">
                                        <form class="mt-2" method="post" action="${ctx}/seller/orders" data-confirm="<fmt:message key='sellerOrders.noShowConfirm'/>">
                                            <t:csrf/>
                                            <input type="hidden" name="action" value="noshow">
                                            <input type="hidden" name="orderId" value="${o.id}">
                                            <button class="btn btn-sm btn-outline-danger text-nowrap"><fmt:message key="sellerOrders.noShow"/></button>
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
</t:page>
