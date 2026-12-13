<t:page title="adminOrders.title" active="aorders">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><fmt:message key="adminOrders.heading"/></h1></div>
    <nav class="sb-chips mb-3" aria-label="<fmt:message key='common.filter'/>">
        <a class="sb-chip ${empty status ? 'active' : ''}" href="${ctx}/admin/orders"><fmt:message key="common.all"/></a>
        <c:forEach items="${statuses}" var="st"><a class="sb-chip ${status == st ? 'active' : ''}" href="${ctx}/admin/orders?status=${st}"><fmt:message key="status.order.${st}"/></a></c:forEach>
    </nav>
    <c:choose>
        <c:when test="${empty orders}"><t:empty icon="receipt" title="adminOrders.emptyTitle"/></c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="adminOrders.heading"/></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="sellerOrders.order"/></th>
                            <th scope="col"><fmt:message key="field.shopName"/></th>
                            <th scope="col"><fmt:message key="adminOrders.customer"/></th>
                            <th scope="col"><fmt:message key="common.total"/></th>
                            <th scope="col"><fmt:message key="order.payment"/></th>
                            <th scope="col"><fmt:message key="common.status"/></th>
                            <th scope="col"><fmt:message key="common.date"/></th>
                            <th scope="col"><fmt:message key="common.actions"/></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${orders}" var="o">
                            <tr>
                                <td>#${o.id}<div class="small text-muted">${o.itemCount} <fmt:message key="common.qty"/></div></td>
                                <td class="small"><c:out value="${o.shopName}"/></td>
                                <td class="small"><c:out value="${o.customerName}"/></td>
                                <td class="nowrap">${o.total}<div class="small text-accent">−${o.savings}</div></td>
                                <td class="small"><c:if test="${not empty o.paymentType}"><fmt:message key="payment.${o.paymentType}"/><br></c:if><t:status value="${o.paymentStatus}" prefix="status.payment"/></td>
                                <td><t:status value="${o.status}" prefix="status.order"/></td>
                                <td class="small nowrap">${sb:dateTime(o.createdAt)}</td>
                                <td>
                                    <c:if test="${o.status == 'HELD' or o.status == 'CONFIRMED'}">
                                        <form method="post" action="${ctx}/admin/orders" class="d-flex gap-1 align-items-center"
                                              data-confirm="<fmt:message key='adminOrders.cancelConfirm'><fmt:param value='${o.id.toString()}'/></fmt:message>">
                                            <t:csrf/>
                                            <input type="hidden" name="orderId" value="${o.id}">
                                            <label class="visually-hidden" for="f-reason-${o.id}"><fmt:message key="adminOrders.reason"/></label>
                                            <input class="form-control form-control-sm" id="f-reason-${o.id}" name="reason" maxlength="300" required
                                                   placeholder="<fmt:message key='adminOrders.reason'/>">
                                            <button type="submit" class="btn btn-sm btn-outline-danger nowrap"><fmt:message key="adminOrders.cancel"/></button>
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
