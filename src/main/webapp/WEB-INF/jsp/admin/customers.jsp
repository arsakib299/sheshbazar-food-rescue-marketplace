<t:page title="adminCustomers.title" active="customers">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><fmt:message key="adminCustomers.heading"/></h1></div>
    <c:choose>
        <c:when test="${empty customers}"><t:empty icon="people" title="adminCustomers.emptyTitle"/></c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="adminCustomers.heading"/></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="field.fullName"/></th>
                            <th scope="col"><fmt:message key="field.mobile"/></th>
                            <th scope="col"><fmt:message key="adminCustomers.noShows"/></th>
                            <th scope="col"><fmt:message key="payment.CASH_ON_PICKUP"/></th>
                            <th scope="col"><fmt:message key="common.status"/></th>
                            <th scope="col"><span class="visually-hidden"><fmt:message key="common.actions"/></span></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${customers}" var="cu">
                            <tr class="${cu.active ? '' : 'text-muted'}">
                                <td><strong><c:out value="${cu.fullName}"/></strong><div class="small text-muted"><c:out value="${cu.email}"/></div></td>
                                <td><c:out value="${cu.mobile}"/></td>
                                <td>${cu.noShowCount}</td>
                                <td><span class="sb-badge ${cu.codAllowed ? 'tone-success' : 'tone-danger'}"><fmt:message key="${cu.codAllowed ? 'account.codOn' : 'account.codOff'}"/></span></td>
                                <td><span class="sb-badge ${cu.active ? 'tone-success' : 'tone-neutral'}"><fmt:message key="${cu.active ? 'adminCustomers.active' : 'adminCustomers.disabled'}"/></span></td>
                                <td class="text-end nowrap">
                                    <form method="post" action="${ctx}/admin/customers" class="d-inline-flex gap-1">
                                        <t:csrf/>
                                        <input type="hidden" name="userId" value="${cu.id}">
                                        <c:if test="${cu.noShowCount > 0 or not cu.codAllowed}">
                                            <button class="btn btn-sm btn-soft" name="action" value="resetNoShow"><fmt:message key="adminCustomers.reset"/></button>
                                        </c:if>
                                        <c:choose>
                                            <c:when test="${cu.active}"><button class="btn btn-sm btn-outline-danger" name="action" value="disable"><fmt:message key="adminCustomers.disable"/></button></c:when>
                                            <c:otherwise><button class="btn btn-sm btn-outline-primary" name="action" value="enable"><fmt:message key="adminCustomers.enable"/></button></c:otherwise>
                                        </c:choose>
                                    </form>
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
