<t:page title="adminSeller.title" active="sellers">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="s" value="${detail.seller}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/admin/sellers"><fmt:message key="adminSellers.heading"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${s.shop.name}"/></li>
        </ol>
    </nav>
    <div class="page-head">
        <h1><c:out value="${s.shop.name}"/></h1>
        <t:status value="${s.status}" prefix="status.seller"/>
    </div>
    <div class="row g-4">
        <div class="col-lg-7">
            <section class="sb-card sb-card-body">
                <h2 class="h4"><fmt:message key="adminSeller.details"/></h2>
                <dl class="row dl-tight mb-0">
                    <dt class="col-sm-4"><fmt:message key="adminSellers.owner"/></dt><dd class="col-sm-8"><c:out value="${s.fullName}"/></dd>
                    <dt class="col-sm-4"><fmt:message key="field.mobile"/></dt>
                    <dd class="col-sm-8"><c:out value="${s.mobile}"/></dd>
                    <dt class="col-sm-4"><fmt:message key="field.email"/></dt>
                    <dd class="col-sm-8"><c:out value="${s.email}"/>
                        <span class="sb-badge ${s.emailVerified ? 'tone-success' : 'tone-danger'}"><fmt:message key="${s.emailVerified ? 'shop.emailVerified' : 'adminSellers.emailUnverified'}"/></span></dd>
                    <dt class="col-sm-4"><fmt:message key="field.shopCategory"/></dt><dd class="col-sm-8"><fmt:message key="shopCategory.${s.shop.category}"/></dd>
                    <dt class="col-sm-4"><fmt:message key="field.shopAddress"/></dt>
                    <dd class="col-sm-8"><c:out value="${s.shop.address}"/>, <c:out value="${s.shop.area}"/>, <c:out value="${s.shop.district}"/>, <c:out value="${s.shop.division}"/></dd>
                    <dt class="col-sm-4"><fmt:message key="field.zone"/></dt><dd class="col-sm-8"><c:out value="${s.shop.zoneName}"/>
                        <span class="small text-muted">(${s.shop.location})</span></dd>
                    <dt class="col-sm-4"><fmt:message key="adminSeller.registered"/></dt><dd class="col-sm-8">${sb:fullDateTime(s.createdAt)}</dd>
                    <c:if test="${not empty s.adminNote}">
                        <dt class="col-sm-4"><fmt:message key="adminSeller.lastNote"/></dt><dd class="col-sm-8"><c:out value="${s.adminNote}"/></dd>
                    </c:if>
                </dl>
            </section>
            <section class="sb-card mt-4">
                <div class="sb-card-body pb-2"><h2 class="h4 mb-0"><fmt:message key="adminSeller.history"/></h2></div>
                <c:choose>
                    <c:when test="${empty detail.history}"><p class="sb-card-body pt-0 text-muted mb-0"><fmt:message key="adminSeller.noHistory"/></p></c:when>
                    <c:otherwise>
                        <ul class="list-unstyled mb-0">
                            <c:forEach items="${detail.history}" var="h">
                                <li class="sb-card-body border-top py-3">
                                    <strong><fmt:message key="audit.${h.action}"/></strong>
                                    <span class="small text-muted"> · <c:out value="${h.actorName}"/> · ${sb:dateTime(h.createdAt)}</span>
                                    <c:if test="${not empty h.reason}"><div class="small"><c:out value="${h.reason}"/></div></c:if>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="sb-card sb-card-body next-panel ${s.status == 'PENDING' ? '' : 'calm'}" aria-labelledby="decide-h">
                <h2 class="h4" id="decide-h"><fmt:message key="adminSeller.decide"/></h2>
                <c:if test="${s.status == 'PENDING' and not s.emailVerified}">
                    <div class="alert alert-warning"><i class="bi bi-envelope" aria-hidden="true"></i><div><fmt:message key="adminSeller.needsEmail"/></div></div>
                </c:if>
                <form method="post" action="${ctx}/admin/seller?id=${s.id}" novalidate>
                    <t:csrf/>
                    <div class="mb-3">
                        <label class="form-label" for="f-reason"><fmt:message key="adminSeller.reason"/></label>
                        <textarea class="form-control ${not empty errors.reason ? 'is-invalid' : ''}" id="f-reason" name="reason" rows="3" maxlength="500"
                                  aria-describedby="h-reason${not empty errors.reason ? ' e-reason' : ''}"><c:out value="${form.reason}"/></textarea>
                        <div class="form-text" id="h-reason"><fmt:message key="adminSeller.reasonHint"/></div>
                        <t:fieldError name="reason"/>
                    </div>
                    <div class="d-grid gap-2">
                        <c:choose>
                            <c:when test="${s.status == 'PENDING'}">
                                <button class="btn btn-primary" name="decision" value="APPROVE" ${s.emailVerified ? '' : 'disabled'}><i class="bi bi-check2-circle" aria-hidden="true"></i><fmt:message key="decision.APPROVE"/></button>
                                <button class="btn btn-outline-primary" name="decision" value="REQUEST_INFO"><i class="bi bi-chat-left-text" aria-hidden="true"></i><fmt:message key="decision.REQUEST_INFO"/></button>
                                <button class="btn btn-outline-danger" name="decision" value="REJECT"><i class="bi bi-x-circle" aria-hidden="true"></i><fmt:message key="decision.REJECT"/></button>
                            </c:when>
                            <c:when test="${s.status == 'VERIFIED'}">
                                <button class="btn btn-outline-danger" name="decision" value="SUSPEND"><i class="bi bi-pause-circle" aria-hidden="true"></i><fmt:message key="decision.SUSPEND"/></button>
                            </c:when>
                            <c:when test="${s.status == 'SUSPENDED'}">
                                <button class="btn btn-primary" name="decision" value="REINSTATE"><i class="bi bi-play-circle" aria-hidden="true"></i><fmt:message key="decision.REINSTATE"/></button>
                            </c:when>
                            <c:otherwise><p class="text-muted small mb-0"><fmt:message key="adminSeller.waitingResubmit"/></p></c:otherwise>
                        </c:choose>
                    </div>
                </form>
            </section>
        </div>
    </div>
</t:page>
