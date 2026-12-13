<t:page title="donate.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="l" value="${plan.listing}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/seller/donations"><fmt:message key="donations.title"/></a></li>
            <li class="breadcrumb-item"><a href="${ctx}/seller/donate"><fmt:message key="donate.title"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${l.title}"/></li>
        </ol>
    </nav>
    <div class="row justify-content-center">
        <div class="col-12 col-lg-8">
            <h1 class="mt-2"><fmt:message key="donate.heading"/></h1>
            <p class="text-muted"><fmt:message key="donate.sub"/></p>
            <c:choose>
                <c:when test="${not plan.possible}">
                    <t:empty icon="clock-history" title="donate.blocked.title" text="${plan.blockedKey}" href="/seller/listings" action="donate.backToListings"/>
                </c:when>
                <c:when test="${empty partners}">
                    <t:empty icon="people" title="donate.noPartners" text="donate.noPartnersText" href="/seller/listing?id=${l.id}" action="common.back"/>
                </c:when>
                <c:otherwise>
                    <form method="post" action="${ctx}/seller/donate?listing=${l.id}" class="sb-card sb-card-body" novalidate>
                        <t:csrf/>
                        <div class="prod-line mb-3">
                            <t:thumb productId="${l.imageProductId}" version="${l.imageVersion}" size="lg"/>
                            <div>
                                <strong><c:out value="${l.title}"/></strong>
                                <div class="small text-muted"><fmt:message key="donate.inStock"><fmt:param value="${l.stock}"/></fmt:message></div>
                                <t:dietBadges tags="${l.dietaryTags}" box="${l.rescueBox}"/>
                            </div>
                        </div>
                        <fieldset class="mb-3">
                            <legend class="form-label mb-0"><fmt:message key="donate.who"/></legend>
                            <p class="small text-muted mb-2"><fmt:message key="donate.whoHint"/></p>
                            <div class="d-grid gap-2">
                                <c:forEach items="${partners}" var="p" varStatus="s">
                                    <label class="sb-choice"><input class="form-check-input" type="radio" name="ngoId" value="${p.ngo.id}" data-name="<c:out value='${p.ngo.name}'/>" ${form.ngoId == p.ngo.key ? 'checked' : ''}>
                                        <span><strong><c:out value="${p.ngo.name}"/></strong>
                                            <span class="sb-badge tone-neutral"><fmt:message key="ngoKind.${p.ngo.kind}"/></span>
                                            <c:if test="${saidNo[p.ngo.id]}"><span class="sb-badge tone-warning"><fmt:message key="donate.saidNo"/></span></c:if>
                                            <span class="d-block"><c:out value="${p.ngo.about}"/></span>
                                            <span class="d-block small text-muted"><i class="bi bi-geo-alt" aria-hidden="true"></i> <c:out value="${p.ngo.address}"/> · <fmt:message key="donate.away"><fmt:param value="${sb:km(p.km)}"/></fmt:message>
                                                <c:if test="${p.collected > 0}"> · <fmt:message key="donate.collected"><fmt:param value="${p.collected}"/></fmt:message></c:if></span></span></label>
                                </c:forEach>
                            </div>
                            <c:if test="${fn:length(partners) > 1}">
                                <div class="form-check mt-3">
                                    <input class="form-check-input" type="checkbox" id="f-others" name="askOthers" value="1" ${form.askOthers == '1' ? 'checked' : ''} aria-describedby="h-others">
                                    <label class="form-check-label fw-semibold" for="f-others"><fmt:message key="donate.askOthers"/></label>
                                    <div class="form-text mt-0" id="h-others"><fmt:message key="donate.askOthersHint"/></div>
                                </div>
                            </c:if>
                            <p class="small text-muted mt-2 mb-0"><fmt:message key="${partners[0].ngo.demo ? 'donate.checkedDemo' : 'donate.checked'}"/></p>
                            <t:fieldError name="ngoId"/>
                        </fieldset>
                        <div class="row">
                            <div class="col-sm-4"><t:field name="quantity" label="donate.quantity" type="number" min="1" max="${l.stock}" inputmode="numeric" required="true"/></div>
                            <div class="col-sm-8"><t:field name="collectBy" label="donate.collectBy" type="datetime-local" max="${sb:inputValue(plan.latest)}" required="true"/></div>
                        </div>
                        <p class="small text-muted"><i class="bi bi-shield-check" aria-hidden="true"></i>
                            <fmt:message key="donate.latest"><fmt:param value="${sb:dateTime(plan.latest)}"/></fmt:message></p>
                        <div class="mb-3">
                            <label class="form-label" for="f-note"><fmt:message key="donate.note"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                            <textarea class="form-control" id="f-note" name="note" rows="2" maxlength="300" aria-describedby="h-note"><c:out value="${form.note}"/></textarea>
                            <div class="form-text" id="h-note"><fmt:message key="donate.noteHint"/></div>
                            <t:fieldError name="note"/>
                        </div>
                        <ul class="small text-muted ps-3">
                            <li><fmt:message key="donate.rule1"/></li>
                            <li><fmt:message key="donate.rule2"/></li>
                            <li><fmt:message key="donate.rule3"/></li>
                        </ul>
                        <fieldset class="mb-3">
                            <legend class="form-label"><fmt:message key="donate.lang"/></legend>
                            <div class="d-flex flex-wrap gap-4">
                                <div class="form-check"><input class="form-check-input" type="radio" name="lang" id="f-lang-bn" value="bn" ${form.lang == 'en' ? '' : 'checked'}><label class="form-check-label" for="f-lang-bn" lang="bn">বাংলা</label></div>
                                <div class="form-check"><input class="form-check-input" type="radio" name="lang" id="f-lang-en" value="en" ${form.lang == 'en' ? 'checked' : ''}><label class="form-check-label" for="f-lang-en" lang="en">English</label></div>
                            </div>
                            <div class="form-text mt-0"><fmt:message key="donate.langHint"/></div>
                        </fieldset>
                        <p class="small"><fmt:message key="donate.confirm"/></p>
                        <p class="mb-2" hidden><fmt:message key="donate.to"/> <strong data-donate-to></strong></p>
                        <button type="submit" class="btn btn-primary btn-lg w-100"><i class="bi bi-send" aria-hidden="true"></i><fmt:message key="donate.send"/></button>
                    </form>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</t:page>
