<t:page title="growth.title" active="dashboard">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><div>
        <h1><fmt:message key="growth.heading"/></h1>
        <p class="text-muted small mb-0"><fmt:message key="growth.sub"><fmt:param value="${weeks}"/></fmt:message></p>
    </div></div>

    <div class="row g-3">
        <c:forEach items="${growth.series}" var="s">
            <div class="col-md-6"><t:weekBars series="${s}"/></div>
        </c:forEach>
    </div>

    <details class="mt-3">
        <summary class="small"><fmt:message key="growth.tableToggle"/></summary>
        <div class="sb-card mt-2"><div class="table-responsive">
            <table class="table sb-table mb-0">
                <caption class="visually-hidden"><fmt:message key="growth.heading"/></caption>
                <thead><tr>
                    <th scope="col"><fmt:message key="growth.week"/></th>
                    <c:forEach items="${growth.series}" var="s"><th scope="col" class="text-end"><fmt:message key="growth.series.${s.key}"/></th></c:forEach>
                </tr></thead>
                <tbody>
                <c:forEach begin="0" end="${weeks - 1}" var="i">
                    <tr>
                        <th scope="row" class="fw-normal">${growth.series[0].points[i].label}<c:if test="${growth.series[0].points[i].current}"> <span class="text-muted small">(<fmt:message key="growth.now"/>)</span></c:if></th>
                        <c:forEach items="${growth.series}" var="s"><td class="text-end">${s.points[i].value}</td></c:forEach>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div></div>
    </details>

    <section class="mt-5" aria-labelledby="quiet-h">
        <h2 class="h5" id="quiet-h"><i class="bi bi-telephone-outbound text-accent" aria-hidden="true"></i> <fmt:message key="growth.quietHeading"><fmt:param value="${quietDays}"/></fmt:message></h2>
        <p class="small text-muted"><fmt:message key="growth.quietSub"/></p>
        <c:choose>
            <c:when test="${empty growth.quietShops}">
                <p class="small"><i class="bi bi-emoji-smile text-brand" aria-hidden="true"></i> <fmt:message key="growth.quietNone"/></p>
            </c:when>
            <c:otherwise>
                <div class="sb-card"><div class="table-responsive">
                    <table class="table sb-table mb-0">
                        <caption class="visually-hidden"><fmt:message key="growth.quietHeading"><fmt:param value="${quietDays}"/></fmt:message></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="field.shopName"/></th>
                            <th scope="col"><fmt:message key="adminSellers.owner"/></th>
                            <th scope="col"><fmt:message key="growth.lastDeal"/></th>
                            <th scope="col"><fmt:message key="growth.joined"/></th>
                            <th scope="col"><span class="visually-hidden"><fmt:message key="common.actions"/></span></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${growth.quietShops}" var="q">
                            <tr>
                                <td><strong><c:out value="${q.shopName}"/></strong></td>
                                <td><c:out value="${q.ownerName}"/><div class="small"><a href="tel:${fn:escapeXml(q.mobile)}"><c:out value="${q.mobile}"/></a></div></td>
                                <td class="small nowrap"><c:choose>
                                    <c:when test="${empty q.lastDealAt}"><span class="sb-badge tone-warning"><fmt:message key="growth.never"/></span></c:when>
                                    <c:otherwise>${sb:dateTime(q.lastDealAt)}</c:otherwise>
                                </c:choose></td>
                                <td class="small nowrap">${sb:dateTime(q.joinedAt)}</td>
                                <td class="text-end"><a class="btn btn-sm btn-soft" href="${ctx}/admin/seller?id=${q.sellerId}"><fmt:message key="common.view"/></a></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div></div>
            </c:otherwise>
        </c:choose>
    </section>
</t:page>
