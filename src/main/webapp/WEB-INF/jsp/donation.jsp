<t:page title="donation.title">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center py-3 py-md-4">
        <div class="col-12 col-md-9 col-lg-7">
            <c:choose>
                <c:when test="${empty d}">
                    <div class="sb-card sb-card-body">
                        <h1 class="h3"><i class="bi bi-link-45deg text-danger" aria-hidden="true"></i> <fmt:message key="donation.invalid"/></h1>
                        <p class="text-muted mb-0"><fmt:message key="donation.invalidText"/></p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="sb-card sb-card-body">
                        <div class="d-flex justify-content-between gap-2 align-items-start mb-1">
                            <p class="text-muted mb-0"><fmt:message key="donation.from"><fmt:param><c:out value="${d.shop.name}"/></fmt:param></fmt:message></p>
                            <div class="text-nowrap"><c:if test="${view == d.status.name()}"><t:status value="${d.status}" prefix="status.donation"/></c:if></div>
                        </div>
                        <h1 class="h2">${d.quantity} × <c:out value="${d.title}"/></h1>
                        <t:dietBadges tags="${d.dietaryTags}" box="${empty d.batchId}"/>
                        <c:if test="${not empty errorKey}">
                            <div class="alert alert-danger" role="alert"><i class="bi bi-exclamation-triangle" aria-hidden="true"></i>
                                <div><fmt:message key="${errorKey}"/></div></div>
                        </c:if>
                        <c:if test="${view == 'ACCEPTED'}">
                            <div class="bg-brand-soft rounded-3 p-3 my-3 text-center" role="status">
                                <div class="small"><fmt:message key="donation.showCode"/></div>
                                <div class="display-5 fw-bold donation-code">${d.pickupCode}</div>
                            </div>
                        </c:if>
                        <dl class="row dl-tight my-3">
                            <dt class="col-sm-4"><fmt:message key="donation.collectBy"/></dt>
                            <dd class="col-sm-8"><strong>${sb:dateTime(d.collectBy)}</strong><c:if test="${view == 'ACCEPTED'}"> <t:countdown end="${d.collectBy}"/></c:if></dd>
                            <dt class="col-sm-4"><fmt:message key="donation.address"/></dt>
                            <dd class="col-sm-8"><c:out value="${d.shop.address}"/>, <c:out value="${d.shop.area}"/><br>
                                <a href="${ctx}/map/directions?id=${d.shopId}" target="_blank" rel="noopener noreferrer"><i class="bi bi-map" aria-hidden="true"></i> <fmt:message key="mail.directions"/></a></dd>
                            <c:if test="${not empty d.expiryAt}">
                                <dt class="col-sm-4"><fmt:message key="donation.expiry"/></dt><dd class="col-sm-8">${sb:fullDateTime(d.expiryAt)}</dd>
                            </c:if>
                            <c:if test="${view == 'ACCEPTED'}">
                                <dt class="col-sm-4"><fmt:message key="donation.phone"/></dt><dd class="col-sm-8"><a href="tel:<c:out value='${d.sellerMobile}'/>"><c:out value="${d.sellerMobile}"/></a></dd>
                            </c:if>
                            <c:if test="${d.food and not d.dietaryTags.allergensStated and empty d.dietaryTags.own}">
                                <dt class="col-sm-4"><fmt:message key="mail.donation.allergens"/></dt><dd class="col-sm-8"><fmt:message key="mail.donation.allergensUnknown"/></dd>
                            </c:if>
                            <c:if test="${not empty d.note}">
                                <dt class="col-sm-4"><fmt:message key="donation.note"/></dt><dd class="col-sm-8"><c:out value="${d.note}"/></dd>
                            </c:if>
                        </dl>
                        <c:if test="${view == 'OFFERED' or view == 'ACCEPTED'}">
                            <a href="${ctx}/map/directions?id=${d.shopId}" target="_blank" rel="noopener noreferrer"><img class="img-fluid rounded-3 border keep" src="${ctx}/map/shop?id=${d.shopId}" width="640" height="260"
                                alt="<fmt:message key='mail.mapAlt'><fmt:param value='${fn:escapeXml(d.shop.name)}'/></fmt:message>"></a>
                            <p class="small text-muted mb-3">© OpenStreetMap contributors</p>
                        </c:if>
                        <c:choose>
                            <c:when test="${answerable}">
                                <p class="small text-muted"><fmt:message key="donation.answerBy"/> <t:countdown end="${d.respondBy}"/></p>
                                <form method="post" action="${ctx}/donation" class="d-grid gap-2">
                                    <t:csrf/>
                                    <input type="hidden" name="t" value="<c:out value='${token}'/>">
                                    <button class="btn btn-primary btn-lg" name="action" value="accept"><i class="bi bi-check2-circle" aria-hidden="true"></i><fmt:message key="donation.accept"/></button>
                                    <button class="btn btn-outline-secondary" name="action" value="decline"><fmt:message key="donation.decline"/></button>
                                </form>
                                <p class="small text-muted mt-3 mb-0"><fmt:message key="donation.free"/></p>
                            </c:when>
                            <c:when test="${view == 'OFFERED'}"><p class="mb-0"><fmt:message key="donation.end.EXPIRED"/></p></c:when>
                            <c:otherwise><p class="mb-0"><fmt:message key="donation.end.${view}"/></p></c:otherwise>
                        </c:choose>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</t:page>
