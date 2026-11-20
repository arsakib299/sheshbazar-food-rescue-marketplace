<t:page title="notifications.title" active="notifications">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <h1><fmt:message key="notifications.heading"/></h1>
        <c:if test="${unreadCount > 0}">
            <form method="post" action="${ctx}/account/notifications"><t:csrf/>
                <button class="btn btn-sm btn-outline-primary" type="submit"><i class="bi bi-check2-all" aria-hidden="true"></i><fmt:message key="notifications.markRead"/></button>
            </form>
        </c:if>
    </div>
    <c:choose>
        <c:when test="${empty notifications}"><t:empty icon="bell" title="notifications.emptyTitle" text="notifications.emptyText"/></c:when>
        <c:otherwise>
            <ul class="list-unstyled sb-card mb-0">
                <c:forEach items="${notifications}" var="n">
                    <li class="sb-card-body border-top py-3 d-flex gap-3 ${n.read ? '' : 'bg-brand-soft'}">
                        <i class="bi ${n.read ? 'bi-bell' : 'bi-bell-fill text-accent'} mt-1" aria-hidden="true"></i>
                        <div class="flex-grow-1 min-w-0">
                            <c:if test="${not n.read}"><span class="visually-hidden"><fmt:message key="notifications.unread"/></span></c:if>
                            <div><fmt:message key="${n.messageKey}"><c:forEach items="${n.argList}" var="a"><fmt:param value="${a}"/></c:forEach></fmt:message></div>
                            <div class="small text-muted">${sb:dateTime(n.createdAt)}
                                <c:if test="${not empty n.link}"> · <a href="${ctx}${n.link}"><fmt:message key="common.view"/></a></c:if></div>
                        </div>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</t:page>
