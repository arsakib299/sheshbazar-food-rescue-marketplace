<t:page title="notifications.title" active="notifications">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="fq" value="${filter == 'ALL' ? '' : filter.name()}"/>
    <div class="page-head">
        <h1><fmt:message key="notifications.heading"/>
            <c:if test="${unreadCount > 0}"><span class="sb-badge tone-accent align-middle fs-6"><fmt:message key="shop.unreadCount"><fmt:param value="${unreadCount}"/></fmt:message></span></c:if></h1>
        <c:if test="${unreadCount > 0}">
            <form method="post" action="${ctx}/account/notifications"><t:csrf/>
                <input type="hidden" name="filter" value="${fq}">
                <button class="btn btn-sm btn-outline-primary" type="submit"><i class="bi bi-check2-all" aria-hidden="true"></i><fmt:message key="notifications.markRead"/></button>
            </form>
        </c:if>
    </div>
    <nav class="notif-tabs mb-3" aria-label="<fmt:message key='notifications.filterLabel'/>">
        <c:forEach items="${filters}" var="f">
                <a class="btn btn-sm ${f == filter ? 'btn-primary' : 'btn-soft'}" href="${ctx}/account/notifications${f == 'ALL' ? '' : '?filter='.concat(f.name())}"
                   <c:if test="${f == filter}">aria-current="page"</c:if>><fmt:message key="notifications.filter.${f}"/></a>
        </c:forEach>
    </nav>
    <c:choose>
        <c:when test="${empty notifications}"><t:empty icon="bell" title="notifications.emptyTitle" text="${filter == 'ALL' ? 'notifications.emptyText' : 'notifications.emptyFiltered'}"/></c:when>
        <c:otherwise>
            <ul class="list-unstyled sb-card mb-0">
                <c:forEach items="${notifications}" var="n">
                    <li class="sb-card-body border-top py-3 d-flex gap-3 ${n.read ? '' : 'bg-brand-soft'}">
                        <i class="bi ${n.read ? 'bi-bell' : 'bi-bell-fill text-accent'} mt-1" aria-hidden="true"></i>
                        <div class="flex-grow-1 min-w-0">
                            <c:if test="${not n.read}"><span class="visually-hidden"><fmt:message key="notifications.unread"/></span></c:if>
                            <div><fmt:message key="${n.messageKey}"><c:forEach items="${n.argList}" var="a"><fmt:param value="${sb:arg(a)}"/></c:forEach></fmt:message></div>
                            <div class="small text-muted d-flex flex-wrap align-items-center gap-2 mt-1">
                                <span>${sb:dateTime(n.createdAt)}</span>
                                <span class="sb-badge ${n.read ? 'tone-neutral' : 'tone-accent'}"><fmt:message key="${n.read ? 'notifications.read' : 'notifications.new'}"/></span>
                                <c:if test="${not empty n.link}">
                                    <c:choose>
                                        <c:when test="${n.read}"><a href="${ctx}${n.link}"><fmt:message key="common.view"/></a></c:when>
                                        <c:otherwise>
                                            <form method="post" action="${ctx}/account/notifications" class="d-inline"><t:csrf/>
                                                <input type="hidden" name="action" value="open"><input type="hidden" name="id" value="${n.id}">
                                                <input type="hidden" name="next" value="<c:out value='${n.link}'/>"><input type="hidden" name="filter" value="${fq}">
                                                <button type="submit" class="btn btn-link btn-sm p-0 align-baseline"><fmt:message key="common.view"/></button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
                                </c:if>
                                <c:if test="${not n.read}">
                                    <form method="post" action="${ctx}/account/notifications" class="d-inline"><t:csrf/>
                                        <input type="hidden" name="action" value="read"><input type="hidden" name="id" value="${n.id}"><input type="hidden" name="filter" value="${fq}">
                                        <button type="submit" class="btn btn-link btn-sm p-0 align-baseline"><i class="bi bi-check2" aria-hidden="true"></i><fmt:message key="notifications.markOne"/></button>
                                    </form>
                                </c:if>
                            </div>
                        </div>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</t:page>
