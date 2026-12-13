<t:page title="issues.title" active="aorders">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><div><h1><fmt:message key="issues.title"/></h1>
        <p class="text-muted small mb-0"><fmt:message key="issues.adminSub"/></p></div></div>
    <c:if test="${empty issues}"><t:empty icon="check2-circle" title="issues.emptyTitle" text="issues.adminEmpty"/></c:if>
    <div class="d-grid gap-3">
        <c:forEach items="${issues}" var="i">
            <section class="sb-card sb-card-body ${i.status == 'ESCALATED' ? 'next-panel' : ''}" aria-labelledby="is-${i.id}">
                <div class="d-flex justify-content-between gap-2 flex-wrap mb-2">
                    <h2 class="h5 mb-0" id="is-${i.id}"><fmt:message key="order.number"><fmt:param value="${i.orderId.toString()}"/></fmt:message> <span class="fw-normal text-muted">· <a href="${ctx}/shop?id=${i.shopId}"><c:out value="${i.shopName}"/></a> · <c:out value="${i.customerName}"/></span></h2>
                    <t:status value="${i.status}" prefix="status.issue"/>
                </div>
                <t:issueBody issue="${i}"/>
                <c:if test="${i.status == 'ESCALATED'}">
                    <c:if test="${empty i.reply}"><p class="small text-danger mt-2 mb-0"><fmt:message key="issue.shopSilent"/></p></c:if>
                    <form method="post" action="${ctx}/admin/issues" class="mt-3 pt-3 border-top">
                        <t:csrf/>
                        <input type="hidden" name="id" value="${i.id}">
                        <label class="form-label" for="nt-${i.id}"><fmt:message key="issue.adminNote"/></label>
                        <textarea class="form-control mb-2" id="nt-${i.id}" name="note" rows="2" maxlength="500" required></textarea>
                        <div class="d-flex flex-wrap gap-2">
                            <button class="btn btn-primary" name="action" value="uphold"><fmt:message key="issue.uphold"/></button>
                            <button class="btn btn-outline-secondary" name="action" value="dismiss"><fmt:message key="issue.dismiss"/></button>
                        </div>
                        <p class="small text-muted mt-2 mb-0"><fmt:message key="issue.decideHint"/></p>
                    </form>
                </c:if>
            </section>
        </c:forEach>
    </div>
</t:page>
