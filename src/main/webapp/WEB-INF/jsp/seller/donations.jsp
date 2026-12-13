<t:page title="donations.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <div><h1><fmt:message key="donations.title"/></h1>
            <p class="text-muted small mb-0"><fmt:message key="donations.sub"/></p></div>
        <a class="btn btn-primary" href="${ctx}/seller/donate"><i class="bi bi-plus-lg" aria-hidden="true"></i><fmt:message key="donate.title"/></a>
    </div>
    <c:if test="${empty open}">
        <section class="sb-card sb-card-body mb-4" aria-labelledby="how-h">
            <h2 class="h5" id="how-h"><fmt:message key="donations.howHeading"/></h2>
            <ol class="mb-0 ps-3">
                <li><fmt:message key="donations.how1"/></li>
                <li><fmt:message key="donations.how2"/></li>
                <li><fmt:message key="donations.how3"/></li>
            </ol>
        </section>
    </c:if>
    <c:if test="${empty open and empty closed}">
        <t:empty icon="box2-heart" title="donations.emptyTitle" text="donations.emptyText" href="/seller/donate" action="donate.title"/>
    </c:if>
    <div class="row g-3">
        <c:forEach items="${open}" var="d">
            <div class="col-lg-6">
                <section class="sb-card sb-card-body h-100" aria-labelledby="dn-${d.id}">
                    <div class="d-flex justify-content-between gap-2 mb-2">
                        <h2 class="h5 mb-0" id="dn-${d.id}">${d.quantity} × <c:out value="${d.title}"/></h2>
                        <div class="text-nowrap"><t:status value="${d.status}" prefix="status.donation"/></div>
                    </div>
                    <ul class="list-unstyled mb-2">
                        <c:forEach items="${d.offers}" var="o">
                            <c:if test="${empty d.ngo or d.ngo.id == o.ngo.id}">
                                <li class="mb-3">
                                    <strong><c:out value="${o.ngo.name}"/></strong> <span class="sb-badge tone-neutral"><fmt:message key="ngoKind.${o.ngo.kind}"/></span>
                                    <c:choose>
                                        <c:when test="${not empty d.ngo}"></c:when>
                                        <c:when test="${o.answer == 'DECLINED'}"><span class="sb-badge tone-danger"><fmt:message key="status.donation.DECLINED"/></span></c:when>
                                        <c:when test="${o.isOpenAt(now)}"><span class="sb-badge tone-warning"><fmt:message key="donations.asked"/></span></c:when>
                                        <c:otherwise><span class="sb-badge tone-neutral"><fmt:message key="donations.askedLater"><fmt:param value="${sb:time(o.opensAt)}"/></fmt:message></span></c:otherwise>
                                    </c:choose>
                                    <div class="small"><c:out value="${o.ngo.about}"/></div>
                                    <div class="small text-muted"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${o.ngo.address}"/></div>
                                    <div class="small text-muted"><i class="bi bi-telephone" aria-hidden="true"></i> <c:out value="${o.ngo.contact}"/>,
                                        <a href="tel:<c:out value='${o.ngo.mobile}'/>"><c:out value="${o.ngo.mobile}"/></a></div>
                                    <c:if test="${not empty whatsapp[o.id]}">
                                        <a class="btn btn-sm btn-outline-primary mt-1" target="_blank" rel="noopener noreferrer" href="<c:out value='${whatsapp[o.id]}'/>"><i class="bi bi-whatsapp" aria-hidden="true"></i><fmt:message key="${empty d.ngo ? 'donations.whatsapp' : 'donations.whatsappReminder'}"/></a>
                                    </c:if>
                                    <c:if test="${not empty demoLinks[o.id]}">
                                        <a class="btn btn-sm btn-soft mt-1" href="${ctx}${demoLinks[o.id]}"><i class="bi bi-eye" aria-hidden="true"></i><fmt:message key="donations.demoView"/></a>
                                    </c:if>
                                </li>
                            </c:if>
                        </c:forEach>
                    </ul>
                    <p class="small text-muted mb-3"><i class="bi bi-clock" aria-hidden="true"></i> <fmt:message key="donations.collectBy"><fmt:param value="${sb:dateTime(d.collectBy)}"/></fmt:message></p>
                    <c:choose>
                        <c:when test="${d.status == 'ACCEPTED'}">
                            <p class="mb-2"><fmt:message key="donations.nextAccepted"/></p>
                            <form method="post" action="${ctx}/seller/donations" class="d-flex gap-2 flex-wrap align-items-end" novalidate>
                                <t:csrf/>
                                <input type="hidden" name="id" value="${d.id}">
                                <div>
                                    <label class="form-label small" for="code-${d.id}"><fmt:message key="donations.code"/></label>
                                    <input class="form-control code-input" id="code-${d.id}" name="code" inputmode="numeric" maxlength="6" pattern="[0-9]{6}" autocomplete="off" required>
                                </div>
                                <button class="btn btn-primary" name="action" value="collected"><i class="bi bi-check2-circle" aria-hidden="true"></i><fmt:message key="donations.confirm"/></button>
                            </form>
                        </c:when>
                        <c:otherwise>
                            <p class="mb-1"><fmt:message key="donations.nextOffered"/></p>
                            <p class="small text-muted mb-0"><fmt:message key="donations.waiting"/> <t:countdown end="${d.respondBy}"/></p>
                        </c:otherwise>
                    </c:choose>
                    <div class="d-flex gap-2 flex-wrap mt-3">
                        <form method="post" action="${ctx}/seller/donations" data-confirm="<fmt:message key='donations.cancelConfirm'/>">
                            <t:csrf/>
                            <input type="hidden" name="id" value="${d.id}">
                            <button class="btn btn-sm btn-link text-danger px-0" name="action" value="cancel"><fmt:message key="donations.cancel"/></button>
                        </form>
                    </div>
                </section>
            </div>
        </c:forEach>
    </div>
    <c:if test="${not empty closed}">
        <h2 class="h5 mt-4"><fmt:message key="donations.history"/></h2>
        <t:donationTable items="${closed}" askAnother="${askAnother}"/>
    </c:if>
</t:page>
