<t:page title="moderation.title" active="moderation">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><fmt:message key="moderation.heading"/></h1></div>

    <section aria-labelledby="queue-h" class="mb-4">
        <h2 class="h4" id="queue-h"><i class="bi bi-flag text-danger" aria-hidden="true"></i> <fmt:message key="moderation.queue"/></h2>
        <c:choose>
            <c:when test="${empty queue}"><t:empty icon="check2-circle" title="moderation.queueEmpty" text="moderation.queueEmptyText"/></c:when>
            <c:otherwise>
                <div class="d-grid gap-3">
                    <c:forEach items="${queue}" var="entry">
                        <c:set var="l" value="${entry.key}"/>
                        <article class="sb-card sb-card-body next-panel">
                            <div class="d-flex justify-content-between flex-wrap gap-2">
                                <div>
                                    <a class="fw-semibold" href="${ctx}/listing?id=${l.id}"><c:out value="${l.title}"/></a>
                                    <div class="small text-muted"><c:out value="${l.shop.name}"/> · <fmt:message key="listings.reports"><fmt:param value="${l.reportCount}"/></fmt:message></div>
                                </div>
                                <t:status value="${l.status}" prefix="status.listing"/>
                            </div>
                            <ul class="small mt-2 mb-2">
                                <c:forEach items="${entry.value}" var="r">
                                    <li><strong><fmt:message key="reportReason.${r.reason}"/></strong> · <c:out value="${r.customerName}"/> · ${sb:dateTime(r.createdAt)}
                                        <c:if test="${not empty r.details}"><div class="text-muted">“<c:out value="${r.details}"/>”</div></c:if></li>
                                </c:forEach>
                            </ul>
                            <form method="post" action="${ctx}/admin/listings" class="d-flex gap-2 flex-wrap align-items-end">
                                <t:csrf/>
                                <input type="hidden" name="listingId" value="${l.id}">
                                <div class="flex-grow-1">
                                    <label class="form-label small" for="note-${l.id}"><fmt:message key="moderation.note"/></label>
                                    <input class="form-control form-control-sm" id="note-${l.id}" name="note" maxlength="300">
                                </div>
                                <c:if test="${l.status == 'PAUSED'}"><button class="btn btn-sm btn-primary" name="resolution" value="RESUME"><fmt:message key="moderation.RESUME"/></button></c:if>
                                <c:if test="${l.status == 'ACTIVE'}"><button class="btn btn-sm btn-outline-primary" name="resolution" value="PAUSE"><fmt:message key="moderation.PAUSE"/></button></c:if>
                                <button class="btn btn-sm btn-soft" name="resolution" value="DISMISS"><fmt:message key="moderation.DISMISS"/></button>
                                <button class="btn btn-sm btn-outline-danger" name="resolution" value="REMOVE"><fmt:message key="moderation.REMOVE"/></button>
                            </form>
                        </article>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section aria-labelledby="all-h">
        <h2 class="h4" id="all-h"><fmt:message key="moderation.all"/></h2>
        <nav class="sb-chips mb-3" aria-label="<fmt:message key='common.filter'/>">
            <a class="sb-chip ${empty status ? 'active' : ''}" href="${ctx}/admin/listings"><fmt:message key="common.all"/></a>
            <c:forEach items="${statuses}" var="st"><a class="sb-chip ${status == st ? 'active' : ''}" href="${ctx}/admin/listings?status=${st}"><fmt:message key="status.listing.${st}"/></a></c:forEach>
        </nav>
        <c:choose>
            <c:when test="${empty all}"><t:empty icon="tags" title="listings.emptyTitle"/></c:when>
            <c:otherwise>
                <div class="sb-card">
                    <div class="table-responsive">
                        <table class="table sb-table">
                            <caption class="visually-hidden"><fmt:message key="moderation.all"/></caption>
                            <thead><tr>
                                <th scope="col"><fmt:message key="listings.item"/></th>
                                <th scope="col"><fmt:message key="field.shopName"/></th>
                                <th scope="col"><fmt:message key="listings.price"/></th>
                                <th scope="col"><fmt:message key="listings.stock"/></th>
                                <th scope="col"><fmt:message key="common.status"/></th>
                                <th scope="col"><span class="visually-hidden"><fmt:message key="common.actions"/></span></th>
                            </tr></thead>
                            <tbody>
                            <c:forEach items="${all}" var="l">
                                <tr>
                                    <td><c:out value="${l.title}"/><c:if test="${l.rescueBox}"> <span class="sb-badge tone-accent"><fmt:message key="deal.box"/></span></c:if></td>
                                    <td class="small"><c:out value="${l.shop.name}"/></td>
                                    <td class="nowrap">${l.payablePrice}</td>
                                    <td>${l.stock}</td>
                                    <td><t:status value="${l.status}" prefix="status.listing"/></td>
                                    <td class="text-end">
                                        <c:if test="${l.status == 'ACTIVE'}">
                                            <form method="post" action="${ctx}/admin/listings"><t:csrf/><input type="hidden" name="listingId" value="${l.id}">
                                                <button class="btn btn-sm btn-outline-primary" name="resolution" value="PAUSE"><fmt:message key="moderation.PAUSE"/></button></form>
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
    </section>
</t:page>
