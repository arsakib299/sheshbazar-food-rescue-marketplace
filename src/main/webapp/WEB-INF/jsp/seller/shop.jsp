<t:page title="shop.title" active="shop">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <h1><fmt:message key="shop.heading"/></h1>
        <t:status value="${seller.status}" prefix="status.seller"/>
    </div>
    <t:verificationBanner seller="${seller}"/>
    <div class="row g-4">
        <div class="col-lg-7">
            <section class="sb-card sb-card-body" aria-labelledby="shop-form-h">
                <h2 class="h4" id="shop-form-h"><fmt:message key="shop.details"/></h2>
                <form method="post" action="${ctx}/seller/shop" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="action" value="update">
                    <div class="row">
                        <div class="col-md-7"><t:field name="shopName" label="field.shopName" required="true" maxlength="120"/></div>
                        <div class="col-md-5 mb-3">
                            <label class="form-label" for="f-shopCategory"><fmt:message key="field.shopCategory"/></label>
                            <select class="form-select" id="f-shopCategory" name="shopCategory">
                                <c:forEach items="${shopCategories}" var="sc">
                                    <option value="${sc}" ${form.shopCategory == sc.name() ? 'selected' : ''}><fmt:message key="shopCategory.${sc}"/></option>
                                </c:forEach>
                            </select>
                            <t:fieldError name="shopCategory"/>
                        </div>
                    </div>
                    <t:field name="shopAddress" label="field.shopAddress" required="true" maxlength="255"/>
                    <div class="row">
                        <div class="col-md-4"><t:field name="division" label="field.division" required="true" maxlength="60"/></div>
                        <div class="col-md-4"><t:field name="district" label="field.district" required="true" maxlength="60"/></div>
                        <div class="col-md-4"><t:field name="area" label="field.area" required="true" maxlength="80"/></div>
                    </div>
                    <div class="mb-3">
                        <label class="form-label" for="f-zoneId"><fmt:message key="field.zone"/></label>
                        <select class="form-select" id="f-zoneId" name="zoneId">
                            <c:forEach items="${zones}" var="z">
                                <option value="${z.id}" ${form.zoneId == z.id ? 'selected' : ''}><c:out value="${z.displayName(lang)}"/></option>
                            </c:forEach>
                        </select>
                        <t:fieldError name="zoneId"/>
                    </div>
                    <div class="row">
                        <div class="col-6"><t:field name="lat" label="field.lat" inputmode="decimal"/></div>
                        <div class="col-6"><t:field name="lon" label="field.lon" inputmode="decimal"/></div>
                    </div>
                    <div class="d-flex gap-2 flex-wrap align-items-center">
                        <button type="submit" class="btn btn-primary"><fmt:message key="common.save"/></button>
                        <button type="button" class="btn btn-soft" data-use-gps data-status="gps-status"><i class="bi bi-crosshair" aria-hidden="true"></i><fmt:message key="gps.useMine"/></button>
                        <span class="small text-muted" id="gps-status" role="status"></span>
                    </div>
                </form>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="sb-card sb-card-body" aria-labelledby="alerts-h">
                <h2 class="h4" id="alerts-h"><i class="bi bi-bell text-brand" aria-hidden="true"></i> <fmt:message key="shop.alerts"/></h2>
                <p class="text-muted small"><fmt:message key="shop.alertsText"/></p>
                <form method="post" action="${ctx}/seller/shop">
                    <t:csrf/>
                    <input type="hidden" name="action" value="thresholds">
                    <fieldset>
                        <legend class="visually-hidden"><fmt:message key="shop.alerts"/></legend>
                        <c:forEach items="${thresholds}" var="th">
                            <label class="sb-choice mb-2">
                                <input class="form-check-input" type="checkbox" name="threshold" value="${th}" ${seller.hasThreshold(th.name()) ? 'checked' : ''}>
                                <span><fmt:message key="threshold.${th}"/></span>
                            </label>
                        </c:forEach>
                    </fieldset>
                    <button type="submit" class="btn btn-outline-primary w-100 mt-1"><fmt:message key="common.save"/></button>
                </form>
            </section>
            <section class="sb-card sb-card-body mt-4">
                <h2 class="h5"><fmt:message key="shop.account"/></h2>
                <dl class="dl-tight mb-0">
                    <dt><fmt:message key="field.fullName"/></dt><dd><c:out value="${seller.fullName}"/></dd>
                    <dt><fmt:message key="field.mobile"/></dt>
                    <dd><c:out value="${seller.mobile}"/>
                        <c:choose>
                            <c:when test="${seller.mobileVerified}"><span class="sb-badge tone-success"><fmt:message key="shop.mobileVerified"/></span></c:when>
                            <c:otherwise><a class="sb-badge tone-warning" href="${ctx}/verify-mobile"><fmt:message key="shop.verifyMobile"/></a></c:otherwise>
                        </c:choose>
                    </dd>
                    <dt><fmt:message key="field.email"/></dt><dd><c:out value="${seller.email}"/></dd>
                </dl>
            </section>
        </div>
    </div>
</t:page>
