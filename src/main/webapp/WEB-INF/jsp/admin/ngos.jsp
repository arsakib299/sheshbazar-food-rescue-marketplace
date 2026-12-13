<t:page title="ngos.title" active="dashboard">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><div>
        <h1><fmt:message key="ngos.title"/></h1>
        <p class="text-muted small mb-0"><fmt:message key="ngos.sub"/></p>
    </div></div>

    <div class="row g-3 mb-4">
        <div class="col-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="ngos.statDonations"/></div><div class="stat-value">${totals.donations}</div></div></div>
        <div class="col-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="ngos.statItems"/></div><div class="stat-value">${totals.items}</div></div></div>
        <div class="col-4"><div class="stat-tile"><div class="stat-label"><fmt:message key="ngos.statValue"/></div><div class="stat-value">${totals.value}</div></div></div>
    </div>

    <div class="row g-4">
        <div class="col-lg-7">
            <h2 class="h5"><fmt:message key="ngos.list"/></h2>
            <c:choose>
                <c:when test="${empty ngos}"><t:empty icon="people" title="ngos.emptyTitle" text="ngos.emptyText"/></c:when>
                <c:otherwise>
                    <div class="d-grid gap-2">
                        <c:forEach items="${ngos}" var="n">
                            <div class="sb-card sb-card-body">
                                <div class="d-flex justify-content-between gap-2">
                                    <div><strong><c:out value="${n.name}"/></strong> <span class="small text-muted">· <fmt:message key="ngoKind.${n.kind}"/></span></div>
                                    <div class="text-nowrap">
                                        <c:if test="${n.demo}"><span class="sb-badge tone-neutral"><fmt:message key="ngos.demo"/></span></c:if>
                                        <span class="sb-badge ${n.active ? 'tone-success' : 'tone-neutral'}"><fmt:message key="${n.active ? 'ngos.active' : 'ngos.paused'}"/></span>
                                    </div>
                                </div>
                                <div class="small"><c:out value="${n.about}"/></div>
                                <div class="small text-muted text-break"><c:out value="${n.contact}"/> · <c:out value="${n.mobile}"/> · <c:out value="${n.email}"/></div>
                                <div class="small text-muted"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${n.address}"/> (<c:out value="${n.zoneName}"/>)</div>
                                <div class="d-flex gap-2 mt-2">
                                    <a class="btn btn-sm btn-soft" href="${ctx}/admin/ngos?edit=${n.id}#ngo-form"><i class="bi bi-pencil" aria-hidden="true"></i><fmt:message key="ngos.edit"/></a>
                                    <form method="post" action="${ctx}/admin/ngos">
                                        <t:csrf/><input type="hidden" name="id" value="${n.id}">
                                        <button class="btn btn-sm btn-outline-secondary" name="action" value="${n.active ? 'disable' : 'enable'}"><fmt:message key="${n.active ? 'ngos.disable' : 'ngos.enable'}"/></button>
                                    </form>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="col-lg-5">
            <section class="sb-card sb-card-body" id="ngo-form" aria-labelledby="ngo-form-h">
                <h2 class="h5" id="ngo-form-h"><fmt:message key="${empty form.id ? 'ngos.add' : 'ngos.editHeading'}"/></h2>
                <p class="small text-muted"><i class="bi bi-info-circle" aria-hidden="true"></i> <fmt:message key="ngos.consent"/></p>
                <form method="post" action="${ctx}/admin/ngos" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="id" value="<c:out value='${form.id}'/>">
                    <t:field name="name" label="ngos.name" required="true" maxlength="120"/>
                    <div class="mb-3">
                        <label class="form-label" for="f-kind"><fmt:message key="ngos.kind"/></label>
                        <select class="form-select ${not empty errors.kind ? 'is-invalid' : ''}" id="f-kind" name="kind">
                            <option value=""><fmt:message key="common.choose"/></option>
                            <c:forEach items="${kinds}" var="k"><option value="${k}" ${form.kind == k.name() ? 'selected' : ''}><fmt:message key="ngoKind.${k}"/></option></c:forEach>
                        </select>
                        <t:fieldError name="kind"/>
                    </div>
                    <t:field name="about" label="ngos.about" required="true" maxlength="200" hint="ngos.aboutHint"/>
                    <t:field name="address" label="ngos.address" required="true" maxlength="255"/>
                    <t:field name="contact" label="ngos.contact" required="true" maxlength="100"/>
                    <t:field name="email" label="field.email" type="email" required="true" maxlength="150" hint="ngos.emailHint"/>
                    <t:field name="mobile" label="field.mobile" type="tel" inputmode="tel" required="true" hint="ngos.mobileHint"/>
                    <div class="mb-3">
                        <label class="form-label" for="f-zoneId"><fmt:message key="field.zone"/></label>
                        <select class="form-select ${not empty errors.zoneId ? 'is-invalid' : ''}" id="f-zoneId" name="zoneId">
                            <option value=""><fmt:message key="common.choose"/></option>
                            <c:forEach items="${zones}" var="z">
                                <option value="${z.id}" ${form.zoneId == z.id ? 'selected' : ''}><c:out value="${z.displayName(lang)}"/></option>
                            </c:forEach>
                        </select>
                        <t:fieldError name="zoneId"/>
                    </div>
                    <div class="mb-3">
                        <label class="form-label" for="f-lang"><fmt:message key="ngos.lang"/></label>
                        <select class="form-select" id="f-lang" name="lang">
                            <option value="bn" lang="bn">বাংলা</option>
                            <option value="en" lang="en" ${form.lang == 'en' ? 'selected' : ''}>English</option>
                        </select>
                    </div>
                    <div class="form-check mb-3">
                        <input class="form-check-input" type="checkbox" id="f-demo" name="demo" value="1" ${form.demo == '1' ? 'checked' : ''} aria-describedby="h-demo">
                        <label class="form-check-label" for="f-demo"><fmt:message key="ngos.demoField"/></label>
                        <div class="form-text mt-0" id="h-demo"><fmt:message key="ngos.demoHint"/></div>
                    </div>
                    <div class="d-flex gap-2">
                        <button class="btn btn-primary flex-grow-1" name="action" value="save"><fmt:message key="common.save"/></button>
                        <c:if test="${not empty form.id}"><a class="btn btn-outline-secondary" href="${ctx}/admin/ngos"><fmt:message key="common.cancel"/></a></c:if>
                    </div>
                </form>
            </section>
        </div>
    </div>

    <c:if test="${not empty donations}">
        <h2 class="h5 mt-5"><fmt:message key="ngos.recent"/></h2>
        <t:donationTable items="${donations}" showShop="true"/>
    </c:if>
</t:page>
