<t:page title="orders.title" active="orders">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <h1 class="mt-2"><fmt:message key="orders.heading"/></h1>
    <c:choose>
        <c:when test="${empty orders}">
            <t:empty icon="receipt" title="orders.emptyTitle" text="orders.emptyText" href="/deals" action="cart.browse"/>
        </c:when>
        <c:otherwise>
            <div class="d-grid gap-3">
                <c:forEach items="${orders}" var="o">
                    <a class="sb-card sb-card-body d-block text-decoration-none text-body" href="${ctx}/customer/order?id=${o.id}">
                        <div class="d-flex justify-content-between gap-2 flex-wrap">
                            <div class="min-w-0">
                                <strong><c:out value="${o.shopName}"/></strong>
                                <div class="small text-muted"><fmt:message key="order.number"><fmt:param value="${o.id.toString()}"/></fmt:message> · ${sb:dateTime(o.createdAt)}</div>
                                <div class="small"><c:forEach items="${o.items}" var="i" varStatus="st">${i.quantity} × <c:out value="${i.title}"/><c:if test="${not st.last}">, </c:if></c:forEach></div>
                                <c:set var="anyPhoto" value="${false}"/>
                                <c:forEach items="${o.items}" var="i"><c:if test="${i.hasImage}"><c:set var="anyPhoto" value="${true}"/></c:if></c:forEach>
                                <c:if test="${anyPhoto and not lowData}"><div class="d-flex gap-1 flex-wrap mt-2"><c:forEach items="${o.items}" var="i" end="3"><t:thumb productId="${i.imageProductId}" version="${i.imageVersion}" size="sm"/></c:forEach></div></c:if>
                            </div>
                            <div class="text-end">
                                <t:status value="${o.status}" prefix="status.order"/>
                                <div class="fw-bold mt-1">${o.total}</div>
                                <c:if test="${o.status == 'HELD'}"><t:countdown end="${o.holdExpiresAt}"/></c:if>
                                <c:if test="${o.status == 'CONFIRMED'}"><div class="small text-brand fw-semibold"><fmt:message key="orders.code"/> ${o.pickupCode}</div></c:if>
                            </div>
                        </div>
                    </a>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</t:page>
