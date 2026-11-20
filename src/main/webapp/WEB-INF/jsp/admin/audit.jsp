<t:page title="audit.title" active="audit">
    <div class="page-head"><h1><fmt:message key="audit.heading"/></h1></div>
    <p class="text-muted small"><fmt:message key="audit.sub"/></p>
    <c:choose>
        <c:when test="${empty entries}"><t:empty icon="journal-text" title="audit.emptyTitle"/></c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="audit.heading"/></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="common.date"/></th>
                            <th scope="col"><fmt:message key="audit.who"/></th>
                            <th scope="col"><fmt:message key="audit.what"/></th>
                            <th scope="col"><fmt:message key="audit.target"/></th>
                            <th scope="col"><fmt:message key="common.reason"/></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${entries}" var="e">
                            <tr>
                                <td class="small nowrap">${sb:fullDateTime(e.createdAt)}</td>
                                <td class="small"><c:out value="${e.actorName}"/></td>
                                <td><fmt:message key="audit.${e.action}"/></td>
                                <td class="small"><c:out value="${e.targetType}"/> #${e.targetId}</td>
                                <td class="small"><c:out value="${e.reason}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</t:page>
