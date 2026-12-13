<t:page title="issues.title" active="sorders">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><div><h1><fmt:message key="issues.title"/></h1>
        <p class="text-muted small mb-0"><fmt:message key="issues.sellerSub"/></p></div>
        <a class="btn btn-outline-primary" href="${ctx}/seller/orders"><fmt:message key="nav.sellerOrders"/></a></div>

    <section class="sb-card sb-card-body mb-4" aria-labelledby="trust-h" id="trust">
        <h2 class="h5" id="trust-h"><fmt:message key="trust.yours"/></h2>
        <t:trustScore trust="${trust}" details="true"/>
        <details class="mt-3"><summary class="small fw-semibold"><fmt:message key="trust.howTitle"/></summary>
            <ul class="small mb-0 mt-2">
                <li><fmt:message key="trust.how1"/></li>
                <li><fmt:message key="trust.how2"/></li>
                <li><fmt:message key="trust.how3"/></li>
                <li><fmt:message key="trust.how4"/></li>
            </ul></details>
    </section>

    <c:if test="${empty issues}"><t:empty icon="check2-circle" title="issues.emptyTitle" text="issues.emptyText"/></c:if>
    <div class="d-grid gap-3">
        <c:forEach items="${issues}" var="i">
            <section class="sb-card sb-card-body ${i.status == 'OPEN' ? 'next-panel' : ''}" aria-labelledby="is-${i.id}">
                <div class="d-flex justify-content-between gap-2 flex-wrap mb-2">
                    <h2 class="h5 mb-0" id="is-${i.id}"><fmt:message key="order.number"><fmt:param value="${i.orderId.toString()}"/></fmt:message> <span class="fw-normal text-muted">· <c:out value="${i.customerName}"/></span></h2>
                    <t:status value="${i.status}" prefix="status.issue"/>
                </div>
                <t:issueBody issue="${i}"/>
                <c:if test="${i.status == 'OPEN'}">
                    <form method="post" action="${ctx}/seller/issues" class="mt-3 pt-3 border-top">
                        <t:csrf/>
                        <input type="hidden" name="id" value="${i.id}">
                        <p class="small mb-2"><fmt:message key="issue.answerBy"/> <t:countdown end="${i.deadline}"/></p>
                        <fieldset class="mb-2"><legend class="form-label"><fmt:message key="issue.yourOffer"/></legend>
                            <div class="d-flex flex-wrap gap-4">
                                <c:forEach items="${offers}" var="f" varStatus="s"><div class="form-check"><input class="form-check-input" type="radio" name="offer" id="of-${i.id}-${f}" value="${f}" required><label class="form-check-label" for="of-${i.id}-${f}"><fmt:message key="issue.offer.${f}"/></label></div></c:forEach>
                            </div></fieldset>
                        <label class="form-label" for="rp-${i.id}"><fmt:message key="issue.yourAnswer"/></label>
                        <textarea class="form-control" id="rp-${i.id}" name="reply" rows="2" maxlength="500" required aria-describedby="rph-${i.id}"></textarea>
                        <div class="form-text mb-2" id="rph-${i.id}"><fmt:message key="issue.answerHint"/></div>
                        <button class="btn btn-primary"><fmt:message key="issue.sendAnswer"/></button>
                    </form>
                </c:if>
                <c:if test="${i.status != 'OPEN'}"><p class="small text-muted mb-0 mt-2"><fmt:message key="issue.sellerState.${i.status}"/></p></c:if>
            </section>
        </c:forEach>
    </div>
</t:page>
