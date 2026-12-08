<t:page title="adminSellers.title" active="sellers">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><fmt:message key="adminSellers.heading"/></h1>
        <a class="btn btn-sm ${pendingChanges > 0 ? 'btn-primary' : 'btn-soft'}" href="${ctx}/admin/changes"><i class="bi bi-pencil-square" aria-hidden="true"></i><fmt:message key="adminChanges.link"/>
            <c:if test="${pendingChanges > 0}"> <span class="badge text-bg-light">${pendingChanges}</span></c:if></a></div>
    <nav class="sb-chips mb-3" aria-label="<fmt:message key='common.filter'/>">
        <a class="sb-chip ${empty status ? 'active' : ''}" href="${ctx}/admin/sellers" ${empty status ? 'aria-current="page"' : ''}><fmt:message key="common.all"/></a>
        <c:forEach items="${statuses}" var="st">
            <a class="sb-chip ${status == st ? 'active' : ''}" href="${ctx}/admin/sellers?status=${st}" ${status == st ? 'aria-current="page"' : ''}><fmt:message key="status.seller.${st}"/></a>
        </c:forEach>
    </nav>
    <c:choose>
        <c:when test="${empty sellers}">
            <t:empty icon="patch-check" title="adminSellers.emptyTitle" text="adminSellers.emptyText"/>
        </c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="adminSellers.heading"/></caption>
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="field.shopName"/></th>
                            <th scope="col"><fmt:message key="adminSellers.owner"/></th>
                            <th scope="col"><fmt:message key="field.zone"/></th>
                            <th scope="col"><fmt:message key="common.status"/></th>
                            <th scope="col"><fmt:message key="adminSellers.since"/></th>
                            <th scope="col"><span class="visually-hidden"><fmt:message key="common.actions"/></span></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${sellers}" var="s">
                            <tr>
                                <td><strong><c:out value="${s.shop.name}"/></strong>
                                    <div class="small text-muted"><c:if test="${not empty s.shop}"><fmt:message key="shopCategory.${s.shop.category}"/></c:if></div></td>
                                <td><c:out value="${s.fullName}"/><div class="small text-muted"><c:out value="${s.mobile}"/>
                                    <c:if test="${not s.emailVerified}"> · <span class="text-danger"><fmt:message key="adminSellers.emailUnverified"/></span></c:if></div></td>
                                <td><c:out value="${s.shop.zoneName}"/></td>
                                <td><t:status value="${s.status}" prefix="status.seller"/></td>
                                <td class="small">${sb:dateTime(s.statusChangedAt)}</td>
                                <td class="text-end"><a class="btn btn-sm ${s.status == 'PENDING' ? 'btn-primary' : 'btn-soft'}" href="${ctx}/admin/seller?id=${s.id}">
                                    <fmt:message key="${s.status == 'PENDING' ? 'adminSellers.review' : 'common.view'}"/></a></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </c:otherwise>
    </c:choose>

    <section class="mt-5" aria-labelledby="invites-h">
        <h2 class="h5" id="invites-h"><i class="bi bi-gift text-accent" aria-hidden="true"></i> <fmt:message key="invite.adminHeading"/></h2>
        <c:choose>
            <c:when test="${empty invites}"><p class="text-muted small"><fmt:message key="invite.adminNone"/></p></c:when>
            <c:otherwise>
                <div class="sb-card"><div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="invite.adminHeading"/></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="invite.adminJoined"/></th>
                            <th scope="col"><fmt:message key="invite.adminRole"/></th>
                            <th scope="col"><fmt:message key="invite.adminBy"/></th>
                            <th scope="col"><fmt:message key="common.date"/></th>
                            <th scope="col"><fmt:message key="invite.adminReward"/></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${invites}" var="i">
                            <tr>
                                <td><c:out value="${i.name}"/></td>
                                <td><fmt:message key="role.${i.role}"/></td>
                                <td><c:out value="${i.referrerName}"/></td>
                                <td class="small nowrap">${sb:dateTime(i.joinedAt)}</td>
                                <td><c:if test="${i.rewarded}"><span class="sb-badge tone-success"><fmt:message key="invite.adminRewarded"/></span></c:if></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div></div>
            </c:otherwise>
        </c:choose>
    </section>
</t:page>
