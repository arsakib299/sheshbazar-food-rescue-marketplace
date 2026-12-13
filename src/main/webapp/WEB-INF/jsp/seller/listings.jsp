<t:page title="listings.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <div><h1><fmt:message key="listings.heading"/></h1>
            <p class="text-muted small mb-0"><fmt:message key="listings.sub"/></p></div>
        <div class="d-flex gap-2 flex-wrap">
            <a class="btn btn-soft" href="${ctx}/seller/donations"><i class="bi bi-box2-heart" aria-hidden="true"></i><fmt:message key="donations.title"/></a>
            <a class="btn btn-outline-primary" href="${ctx}/seller/rescue-box"><i class="bi bi-gift" aria-hidden="true"></i><fmt:message key="listings.newBox"/></a>
            <a class="btn btn-primary" href="${ctx}/seller/products"><i class="bi bi-plus-lg" aria-hidden="true"></i><fmt:message key="listings.publishBatch"/></a>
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
                                    <c:if test="${canDonate[l.id]}"><a class="btn btn-sm btn-outline-primary" href="${ctx}/seller/donate?listing=${l.id}"><fmt:message key="donate.short"/></a></c:if>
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
    <section class="mt-4" id="daily" aria-labelledby="daily-h">
        <h2 class="h5" id="daily-h"><i class="bi bi-arrow-repeat text-brand" aria-hidden="true"></i> <fmt:message key="box.dailyHeading"/></h2>
        <c:choose>
            <c:when test="${empty schedules}">
                <p class="small text-muted mb-0"><fmt:message key="box.dailyEmpty"/> <a href="${pageContext.request.contextPath}/seller/rescue-box"><fmt:message key="box.dailyCreate"/></a></p>
            </c:when>
            <c:otherwise>
                <div class="sb-card">
                    <div class="table-responsive">
                        <table class="table sb-table mb-0">
                            <caption class="visually-hidden"><fmt:message key="box.dailyHeading"/></caption>
                            <thead><tr>
                                <th scope="col"><fmt:message key="box.name"/></th>
                                <th scope="col"><fmt:message key="box.dailyPickup"/></th>
                                <th scope="col"><fmt:message key="box.price"/></th>
                                <th scope="col"><fmt:message key="box.count"/></th>
                                <th scope="col"><fmt:message key="common.status"/></th>
                                <th scope="col"><fmt:message key="common.actions"/></th>
                            </tr></thead>
                            <tbody>
                            <c:forEach items="${schedules}" var="d">
                                <tr>
                                    <td><c:out value="${d.title}"/></td>
                                    <td class="small nowrap">${sb:clock(d.pickupStart)} – ${sb:clock(d.pickupEnd)}</td>
                                    <td class="nowrap">${d.boxPrice}</td>
                                    <td>${d.count}</td>
                                    <td><span class="sb-badge ${d.active ? 'tone-success' : ''}"><fmt:message key="${d.active ? 'box.dailyOn' : 'box.dailyOff'}"/></span></td>
                                    <td class="nowrap">
                                        <form method="post" action="${pageContext.request.contextPath}/seller/listings" class="d-inline">
                                            <t:csrf/><input type="hidden" name="scheduleId" value="${d.id}">
                                            <button class="btn btn-sm btn-outline-secondary" name="action" value="${d.active ? 'daily-pause' : 'daily-resume'}"><fmt:message key="${d.active ? 'box.dailyPause' : 'box.dailyResume'}"/></button>
                                        </form>
                                        <form method="post" action="${pageContext.request.contextPath}/seller/listings" class="d-inline" data-confirm="<fmt:message key='box.dailyDeleteConfirm'/>">
                                            <t:csrf/><input type="hidden" name="scheduleId" value="${d.id}">
                                            <button class="btn btn-sm btn-outline-danger" name="action" value="daily-delete"><fmt:message key="box.dailyDelete"/></button>
                                        </form>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
                <p class="small text-muted mt-2"><fmt:message key="box.dailyExplain"/></p>
            </c:otherwise>
        </c:choose>
    </section>
</t:page>
