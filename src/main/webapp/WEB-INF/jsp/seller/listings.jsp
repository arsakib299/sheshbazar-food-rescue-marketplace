<t:page title="listings.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <h1><fmt:message key="listings.heading"/></h1>
        <div class="d-flex gap-2 flex-wrap">
            <a class="btn btn-outline-primary" href="${ctx}/seller/rescue-box"><i class="bi bi-gift" aria-hidden="true"></i><fmt:message key="listings.newBox"/></a>
            <a class="btn btn-primary" href="${ctx}/seller/products"><i class="bi bi-megaphone" aria-hidden="true"></i><fmt:message key="listings.publishBatch"/></a>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty listings}">
            <t:empty icon="tags" title="listings.emptyTitle" text="listings.emptyText" href="/seller/products" action="listings.publishBatch"/>
        </c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="listings.heading"/></caption>
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="listings.item"/></th>
                            <th scope="col"><fmt:message key="common.status"/></th>
                            <th scope="col"><fmt:message key="listings.price"/></th>
                            <th scope="col"><fmt:message key="listings.stock"/></th>
                            <th scope="col"><fmt:message key="listings.endsIn"/></th>
                            <th scope="col"><span class="visually-hidden"><fmt:message key="common.actions"/></span></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${listings}" var="l">
                            <tr>
                                <td><div class="prod-line"><t:thumb productId="${l.imageProductId}" version="${l.imageVersion}" size="sm"/><div>
                                    <a class="fw-semibold" href="${ctx}/seller/listing?id=${l.id}"><c:out value="${l.title}"/></a>
                                    <div class="small text-muted">
                                        <c:choose>
                                            <c:when test="${l.rescueBox}"><fmt:message key="deal.box"/></c:when>
                                            <c:otherwise><fmt:message key="product.batch"/> <c:out value="${l.batch.batchNumber}"/></c:otherwise>
                                        </c:choose>
                                        <c:if test="${l.reportCount > 0}"> · <span class="text-danger"><i class="bi bi-flag" aria-hidden="true"></i> <fmt:message key="listings.reports"><fmt:param value="${l.reportCount}"/></fmt:message></span></c:if>
                                    </div>
                                </div></div></td>
                                <td><t:status value="${l.status}" prefix="status.listing"/>
                                    <c:if test="${l.status == 'ACTIVE' and l.soldOut}"><span class="sb-badge tone-neutral"><fmt:message key="listings.soldOut"/></span></c:if></td>
                                <td class="nowrap"><strong>${l.payablePrice}</strong>
                                    <c:if test="${l.discountPercent > 0}"><div class="small text-muted"><span class="price-was">${l.originalPrice}</span> −${l.discountPercent}%</div></c:if></td>
                                <td>${l.stock}</td>
                                <td><c:if test="${l.status == 'ACTIVE' or l.status == 'PAUSED'}"><t:countdown end="${l.endsAt}"/></c:if></td>
                                <td class="text-end nowrap">
                                    <a class="btn btn-sm btn-soft" href="${ctx}/seller/listing?id=${l.id}"><fmt:message key="listings.manage"/></a>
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
