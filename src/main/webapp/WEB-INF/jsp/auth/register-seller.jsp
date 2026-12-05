<t:page title="registerSeller.title">
    <div class="row justify-content-center py-3">
        <div class="col-12 col-lg-8">
            <div class="sb-card sb-card-body">
                <h1 class="h2 mb-1"><fmt:message key="registerSeller.heading"/></h1>
                <p class="text-muted"><fmt:message key="registerSeller.sub"/></p>
                <c:if test="${not empty invitedBy}">
                    <div class="alert alert-success d-flex gap-2 align-items-start" role="status"><i class="bi bi-gift" aria-hidden="true"></i>
                        <span><fmt:message key="${invitedBy.seller ? 'invite.invitedByShop' : 'invite.invitedBy'}"><fmt:param><c:out value="${invitedBy.displayName}"/></fmt:param></fmt:message></span></div>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/register/seller" novalidate>
                    <t:csrf/>
                    <fieldset class="mb-2">
                        <legend class="h5"><span class="sb-badge tone-info me-1">1</span><fmt:message key="registerSeller.you"/></legend>
                        <t:field name="fullName" label="field.fullName" required="true" autocomplete="name" maxlength="100"/>
                        <div class="row">
                            <div class="col-md-6"><t:field name="mobile" label="field.mobile" type="tel" required="true" autocomplete="tel" inputmode="tel" hint="field.mobileHint" placeholder="01XXXXXXXXX"/></div>
                            <div class="col-md-6"><t:field name="email" label="field.email" type="email" required="true" autocomplete="email" maxlength="150"/></div>
                        </div>
                    </fieldset>
                    <fieldset class="mb-2">
                        <legend class="h5"><span class="sb-badge tone-info me-1">2</span><fmt:message key="registerSeller.shop"/></legend>
                        <div class="row">
                            <div class="col-md-7"><t:field name="shopName" label="field.shopName" required="true" maxlength="120" autocomplete="organization"/></div>
                            <div class="col-md-5 mb-3">
                                <label class="form-label" for="f-shopCategory"><fmt:message key="field.shopCategory"/> <span class="text-danger" aria-hidden="true">*</span></label>
                                <select class="form-select ${not empty errors.shopCategory ? 'is-invalid' : ''}" id="f-shopCategory" name="shopCategory" required>
                                    <option value=""><fmt:message key="common.choose"/></option>
                                    <c:forEach items="${shopCategories}" var="sc">
                                        <option value="${sc}" ${form.shopCategory == sc.name() ? 'selected' : ''}><fmt:message key="shopCategory.${sc}"/></option>
                                    </c:forEach>
                                </select>
                                <t:fieldError name="shopCategory"/>
                            </div>
                        </div>
                        <t:field name="shopAddress" label="field.shopAddress" required="true" maxlength="255" autocomplete="street-address"/>
                        <div class="row">
                            <div class="col-md-4"><t:field name="division" label="field.division" required="true" maxlength="60" value="${empty form.division ? 'Dhaka' : form.division}"/></div>
                            <div class="col-md-4"><t:field name="district" label="field.district" required="true" maxlength="60" value="${empty form.district ? 'Dhaka' : form.district}"/></div>
                            <div class="col-md-4"><t:field name="area" label="field.area" required="true" maxlength="80"/></div>
                        </div>
                        <div class="mb-3">
                            <label class="form-label" for="f-zoneId"><fmt:message key="field.zone"/> <span class="text-danger" aria-hidden="true">*</span></label>
                            <select class="form-select ${not empty errors.zoneId ? 'is-invalid' : ''}" id="f-zoneId" name="zoneId" required aria-describedby="h-zone">
                                <option value=""><fmt:message key="common.choose"/></option>
                                <c:forEach items="${zones}" var="z">
                                    <option value="${z.id}" ${form.zoneId == z.id.toString() ? 'selected' : ''}><c:out value="${z.displayName(lang)}"/></option>
                                </c:forEach>
                            </select>
                            <div class="form-text" id="h-zone"><fmt:message key="field.zoneHint"/></div>
                            <t:fieldError name="zoneId"/>
                        </div>
                        <details class="mb-3">
                            <summary class="fw-semibold small"><fmt:message key="registerSeller.coords"/></summary>
                            <div class="row mt-2">
                                <div class="col-6"><t:field name="lat" label="field.lat" inputmode="decimal" placeholder="23.7337"/></div>
                                <div class="col-6"><t:field name="lon" label="field.lon" inputmode="decimal" placeholder="90.3929"/></div>
                            </div>
                            <button type="button" class="btn btn-sm btn-soft" data-use-gps data-status="gps-status"><i class="bi bi-crosshair" aria-hidden="true"></i><fmt:message key="gps.useMine"/></button>
                            <span class="small text-muted ms-2" id="gps-status" role="status"></span>
                        </details>
                    </fieldset>
                    <fieldset class="mb-3">
                        <legend class="h5"><span class="sb-badge tone-info me-1">3</span><fmt:message key="registerSeller.security"/></legend>
                        <div class="row">
                            <div class="col-md-6"><t:field name="password" label="field.password" type="password" required="true" autocomplete="new-password" hint="field.passwordHint"/></div>
                            <div class="col-md-6"><t:field name="confirmPassword" label="field.confirmPassword" type="password" required="true" autocomplete="new-password"/></div>
                        </div>
                    </fieldset>
                    <div class="alert alert-info"><i class="bi bi-info-circle" aria-hidden="true"></i><div><fmt:message key="registerSeller.reviewNote"/></div></div>
                    <p class="small text-muted mb-2"><fmt:message key="register.agree"><fmt:param value="${pageContext.request.contextPath}/terms"/><fmt:param value="${pageContext.request.contextPath}/privacy"/></fmt:message></p>
                    <button type="submit" class="btn btn-accent w-100"><fmt:message key="registerSeller.submit"/></button>
                </form>
            </div>
        </div>
    </div>
</t:page>
