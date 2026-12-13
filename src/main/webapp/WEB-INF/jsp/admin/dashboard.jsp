<t:page title="adminDash.title" active="dashboard">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><fmt:message key="adminDash.heading"/></h1>
        <div class="d-flex gap-2 flex-wrap">
            <a class="btn btn-sm btn-soft" href="${ctx}/admin/ngos"><i class="bi bi-box2-heart" aria-hidden="true"></i><fmt:message key="ngos.link"/></a>
            <a class="btn btn-sm btn-soft" href="${ctx}/admin/issues"><i class="bi bi-chat-square-text" aria-hidden="true"></i><fmt:message key="issues.title"/></a>
            <a class="btn btn-sm btn-soft" href="${ctx}/admin/growth"><i class="bi bi-bar-chart-line" aria-hidden="true"></i><fmt:message key="growth.link"/></a>
        </div></div>

    <c:if test="${m.pendingSellers > 0 or m.moderationQueue > 0 or pendingChanges > 0 or openIssues > 0}">
        <section class="sb-card sb-card-body next-panel mb-4" aria-labelledby="todo-h">
            <h2 class="h4" id="todo-h"><fmt:message key="adminDash.todo"/></h2>
            <c:if test="${m.pendingSellers > 0}">
                <div class="action-row">
                    <span><i class="bi bi-patch-check text-accent" aria-hidden="true"></i> <fmt:message key="adminDash.pendingSellers"><fmt:param value="${m.pendingSellers}"/></fmt:message></span>
                    <a class="btn btn-sm btn-primary" href="${ctx}/admin/sellers?status=PENDING"><fmt:message key="adminSellers.review"/></a>
                </div>
            </c:if>
            <c:if test="${pendingChanges > 0}">
                <div class="action-row">
                    <span><i class="bi bi-pencil-square text-accent" aria-hidden="true"></i> <fmt:message key="adminDash.pendingChanges"><fmt:param value="${pendingChanges}"/></fmt:message></span>
                    <a class="btn btn-sm btn-primary" href="${ctx}/admin/changes"><fmt:message key="adminSellers.review"/></a>
                </div>
            </c:if>
            <c:if test="${openIssues > 0}">
                <div class="action-row">
                    <span><i class="bi bi-chat-square-text text-accent" aria-hidden="true"></i> <fmt:message key="issue.adminWaiting"><fmt:param value="${openIssues}"/></fmt:message></span>
                    <a class="btn btn-sm btn-primary" href="${ctx}/admin/issues"><fmt:message key="adminSellers.review"/></a>
                </div>
            </c:if>
            <c:if test="${m.moderationQueue > 0}">
                <div class="action-row">
                    <span><i class="bi bi-flag text-danger" aria-hidden="true"></i> <fmt:message key="adminDash.moderation"><fmt:param value="${m.moderationQueue}"/></fmt:message></span>
                    <a class="btn btn-sm btn-primary" href="${ctx}/admin/listings"><fmt:message key="adminSellers.review"/></a>
                </div>
            </c:if>
        </section>
    </c:if>

    <div class="row g-3">
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-people" aria-hidden="true"></i><div class="stat-label"><fmt:message key="metric.users"/></div><div class="stat-value">${m.totalUsers}</div>
            <div class="small text-muted"><fmt:message key="metric.customers"><fmt:param value="${m.customers}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-shop" aria-hidden="true"></i><div class="stat-label"><fmt:message key="metric.sellers"/></div><div class="stat-value">${m.sellers}</div>
            <div class="small text-muted"><fmt:message key="metric.verified"><fmt:param value="${m.verifiedSellers}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-broadcast" aria-hidden="true"></i><div class="stat-label"><fmt:message key="metric.activeListings"/></div><div class="stat-value">${m.activeListings}</div></div></div>
        <div class="col-6 col-lg-3"><div class="stat-tile"><i class="bi bi-receipt" aria-hidden="true"></i><div class="stat-label"><fmt:message key="metric.orders"/></div><div class="stat-value">${m.orders}</div>
            <div class="small text-muted"><fmt:message key="metric.completed"><fmt:param value="${m.rescued.completedOrders}"/></fmt:message></div></div></div>
        <div class="col-6 col-lg-6"><div class="stat-tile"><i class="bi bi-basket" aria-hidden="true"></i><div class="stat-label"><fmt:message key="metric.rescued"/></div><div class="stat-value">${m.rescued.itemsRescued}</div></div></div>
        <div class="col-6 col-lg-6"><div class="stat-tile"><i class="bi bi-cash-stack" aria-hidden="true"></i><div class="stat-label"><fmt:message key="metric.savings"/></div><div class="stat-value">${m.rescued.savings}</div></div></div>
    </div>
    <p class="small text-muted mt-3"><fmt:message key="metric.note"/></p>

    <section class="sb-card sb-card-body mt-4" id="push-test" aria-labelledby="push-test-h">
        <h2 class="h5" id="push-test-h"><i class="bi bi-bell text-brand" aria-hidden="true"></i> <fmt:message key="adminPush.heading"/></h2>
        <p class="small text-muted"><fmt:message key="adminPush.help"/></p>
        <form method="post" action="${ctx}/admin/push-test" class="d-flex flex-wrap gap-2 align-items-end">
            <t:csrf/>
            <div class="flex-grow-1">
                <label class="form-label small" for="push-login"><fmt:message key="adminPush.login"/></label>
                <input class="form-control" id="push-login" name="login" required maxlength="120" autocomplete="off"
                       placeholder="seller@sheshbazar.test">
            </div>
            <button class="btn btn-primary"><i class="bi bi-send" aria-hidden="true"></i> <fmt:message key="adminPush.send"/></button>
        </form>
    </section>

    <section class="sb-card sb-card-body mt-4 mw-form" id="admin-password" aria-labelledby="admin-password-h">
        <h2 class="h5" id="admin-password-h"><i class="bi bi-shield-lock text-brand" aria-hidden="true"></i> <fmt:message key="account.passwordHeading"/></h2>
        <form method="post" action="${ctx}/admin/password" novalidate>
            <t:csrf/>
            <%-- Hidden username helps password managers update the right entry. --%>
            <input type="text" name="username" value="<c:out value='${adminEmail}'/>" autocomplete="username" hidden>
            <t:field name="currentPassword" label="field.currentPassword" type="password" required="true" autocomplete="current-password"/>
            <t:field name="newPassword" label="field.newPassword" type="password" required="true" autocomplete="new-password" hint="field.passwordHint" maxlength="100"/>
            <t:field name="confirmPassword" label="field.confirmPassword" type="password" required="true" autocomplete="new-password" maxlength="100"/>
            <button type="submit" class="btn btn-outline-primary"><fmt:message key="account.changePassword"/></button>
        </form>
    </section>
</t:page>
