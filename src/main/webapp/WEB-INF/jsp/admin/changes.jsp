<t:page title="adminChanges.title" active="sellers">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><div>
        <h1><fmt:message key="adminChanges.heading"/></h1>
        <p class="text-muted small mb-0"><fmt:message key="adminChanges.sub"/></p>
    </div></div>

    <c:choose>
        <c:when test="${empty pending}">
            <t:empty icon="check2-circle" title="adminChanges.emptyTitle" text="adminChanges.emptyText"/>
        </c:when>
        <c:otherwise>
            <div class="d-grid gap-3">
                <c:forEach items="${pending}" var="r">
                    <section class="sb-card sb-card-body" aria-labelledby="cr-${r.id}">
                        <div class="d-flex justify-content-between flex-wrap gap-2 mb-2">
                            <div>
                                <h2 class="h5 mb-0" id="cr-${r.id}">
                                    <c:choose>
                                        <c:when test="${r.product}"><i class="bi bi-box-seam text-brand" aria-hidden="true"></i> <c:out value="${r.productName}"/></c:when>
                                        <c:otherwise><i class="bi bi-shop text-brand" aria-hidden="true"></i> <fmt:message key="adminChanges.shopDetails"/></c:otherwise>
                                    </c:choose>
                                </h2>
                                <div class="small text-muted"><c:out value="${r.shopName}"/> · ${sb:dateTime(r.createdAt)}
                                    · <a href="${ctx}/admin/seller?id=${r.sellerId}"><fmt:message key="adminChanges.viewSeller"/></a></div>
                            </div>
                            <t:status value="${r.status}" prefix="change.status"/>
                        </div>
                        <t:changeTable request="${r}"/>
                        <c:if test="${r.product}"><p class="small text-muted mt-2 mb-0"><fmt:message key="adminChanges.priceNote"/></p></c:if>
                        <div class="d-flex flex-wrap gap-2 align-items-end mt-3">
                            <form method="post" action="${ctx}/admin/changes">
                                <t:csrf/>
                                <input type="hidden" name="id" value="${r.id}">
                                <button class="btn btn-primary" name="action" value="approve"><i class="bi bi-check-lg" aria-hidden="true"></i><fmt:message key="adminChanges.approve"/></button>
                            </form>
                            <form method="post" action="${ctx}/admin/changes" class="d-flex flex-wrap gap-2 align-items-end flex-grow-1">
                                <t:csrf/>
                                <input type="hidden" name="id" value="${r.id}">
                                <div class="flex-grow-1">
                                    <label class="form-label small mb-1" for="reason-${r.id}"><fmt:message key="adminChanges.reason"/> <span class="text-muted">(<fmt:message key="common.optional"/>)</span></label>
                                    <input class="form-control form-control-sm" id="reason-${r.id}" name="reason" maxlength="300">
                                </div>
                                <button class="btn btn-outline-danger btn-sm" name="action" value="reject"><i class="bi bi-x-lg" aria-hidden="true"></i><fmt:message key="adminChanges.reject"/></button>
                            </form>
                        </div>
                    </section>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>

    <section class="mt-5" aria-labelledby="history-h">
        <h2 class="h5" id="history-h"><fmt:message key="adminChanges.history"/></h2>
        <c:choose>
            <c:when test="${empty decided}"><p class="text-muted small"><fmt:message key="adminChanges.noHistory"/></p></c:when>
            <c:otherwise>
                <div class="sb-card"><div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="adminChanges.history"/></caption>
                        <thead><tr>
                            <th scope="col"><fmt:message key="common.date"/></th>
                            <th scope="col"><fmt:message key="field.shopName"/></th>
                            <th scope="col"><fmt:message key="change.what"/></th>
                            <th scope="col"><fmt:message key="common.status"/></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach items="${decided}" var="r">
                            <tr>
                                <td class="small nowrap">${sb:dateTime(empty r.decidedAt ? r.createdAt : r.decidedAt)}</td>
                                <td><c:out value="${r.shopName}"/><c:if test="${r.product}"><div class="small text-muted"><c:out value="${r.productName}"/></div></c:if></td>
                                <td class="small">
                                    <c:forEach items="${r.fields}" var="f" varStatus="st">
                                        <fmt:message key="change.field.${f.key()}"/>: <t:changeValue field="${f.key()}" value="${f.newValue()}"/><c:if test="${not st.last}"><br></c:if>
                                    </c:forEach>
                                    <c:if test="${not empty r.adminNote}"><div class="text-muted"><fmt:message key="adminChanges.reason"/>: <c:out value="${r.adminNote}"/></div></c:if>
                                </td>
                                <td><t:status value="${r.status}" prefix="change.status"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div></div>
            </c:otherwise>
        </c:choose>
    </section>
</t:page>
