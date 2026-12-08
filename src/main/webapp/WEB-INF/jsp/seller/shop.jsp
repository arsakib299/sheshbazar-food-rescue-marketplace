<t:page title="shop.title" active="shop" map="true" mapScript="shop-map">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="sh" value="${seller.shop}"/>
    <c:set var="maxBytes" value="${maxImageMb * 1024 * 1024}"/>
    <div class="page-head">
        <h1><fmt:message key="shop.heading"/></h1>
        <t:status value="${seller.status}" prefix="status.seller"/>
    </div>
    <t:verificationBanner seller="${seller}"/>

    <%-- Profile header: cover photo, logo, name and open / closed status --%>
    <section class="sb-card shop-hero mb-4" aria-labelledby="shop-hero-h">
        <div class="shop-cover">
            <c:if test="${sh.hasCover}"><img class="keep" src="${ctx}/media/shop?id=${sh.id}&amp;kind=cover&amp;v=${sh.coverVersion}" alt=""></c:if>
        </div>
        <div class="sb-card-body shop-hero-body">
            <div class="shop-logo">
                <c:choose>
                    <c:when test="${sh.hasLogo}"><img class="keep" src="${ctx}/media/shop?id=${sh.id}&amp;kind=logo&amp;v=${sh.logoVersion}" alt="<fmt:message key='shop.logoAlt'><fmt:param value='${fn:escapeXml(sh.name)}'/></fmt:message>"></c:when>
                    <c:otherwise><i class="bi bi-shop" aria-hidden="true"></i></c:otherwise>
                </c:choose>
            </div>
            <div class="min-w-0 flex-grow-1">
                <h2 class="h3 mb-1 text-break" id="shop-hero-h"><c:out value="${sh.name}"/></h2>
                <p class="small text-muted mb-1"><fmt:message key="shopCategory.${sh.category}"/> · <c:out value="${sh.zoneName}"/></p>
                <p class="mb-0 small">
                    <c:choose>
                        <c:when test="${empty openNow}"><span class="sb-badge tone-neutral"><i class="bi bi-clock" aria-hidden="true"></i><fmt:message key="hours.notSet"/></span></c:when>
                        <c:when test="${openNow}"><span class="sb-badge tone-success"><i class="bi bi-door-open" aria-hidden="true"></i><fmt:message key="hours.openNow"/></span></c:when>
                        <c:otherwise><span class="sb-badge tone-danger"><i class="bi bi-door-closed" aria-hidden="true"></i><fmt:message key="hours.closedNow"/></span></c:otherwise>
                    </c:choose>
                    <c:if test="${sh.hasHours()}">
                        <span class="text-muted ms-1"><fmt:message key="hours.range"><fmt:param value="${sb:clock(sh.opensAt)}"/><fmt:param value="${sb:clock(sh.closesAt)}"/></fmt:message><c:if test="${sh.overnight}"> <fmt:message key="hours.overnight"/></c:if></span>
                    </c:if>
                </p>
            </div>
            <c:if test="${sh.verified}">
                <a class="btn btn-soft btn-sm align-self-start" href="${ctx}/shop?id=${sh.id}"><i class="bi bi-eye" aria-hidden="true"></i><fmt:message key="shop.viewPublic"/></a>
            </c:if>
        </div>
    </section>

    <div class="row g-4">
        <div class="col-lg-7">
            <section class="sb-card sb-card-body" aria-labelledby="shop-form-h">
                <h2 class="h4" id="shop-form-h"><fmt:message key="shop.details"/></h2>
                <c:if test="${not empty pendingChange}">
                    <div class="change-pending mb-3" role="status">
                        <p class="mb-2"><i class="bi bi-hourglass-split" aria-hidden="true"></i> <strong><fmt:message key="change.pendingTitle"/></strong>
                            <span class="small text-muted">· ${sb:dateTime(pendingChange.createdAt)}</span></p>
                        <p class="small mb-2"><fmt:message key="change.pendingText"/></p>
                        <t:changeTable request="${pendingChange}"/>
                        <form method="post" action="${ctx}/seller/shop" class="mt-2">
                            <t:csrf/>
                            <input type="hidden" name="action" value="cancelChange">
                            <input type="hidden" name="requestId" value="${pendingChange.id}">
                            <button class="btn btn-sm btn-link text-danger px-0"><fmt:message key="change.cancel"/></button>
                        </form>
                    </div>
                </c:if>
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

                    <fieldset class="mb-2">
                        <legend class="h6 mb-2"><i class="bi bi-clock text-brand" aria-hidden="true"></i> <fmt:message key="hours.heading"/></legend>
                        <div class="row">
                            <div class="col-6"><t:field name="opensAt" label="field.opensAt" type="time" step="300"/></div>
                            <div class="col-6"><t:field name="closesAt" label="field.closesAt" type="time" step="300"/></div>
                        </div>
                        <p class="form-text mt-n2 mb-3"><fmt:message key="hours.hint"/></p>
                    </fieldset>

                    <h3 class="h6 mb-2"><i class="bi bi-geo-alt text-brand" aria-hidden="true"></i> <fmt:message key="shopMap.heading"/></h3>
                    <div class="row">
                        <div class="col-6"><t:field name="lat" label="field.lat" inputmode="decimal"/></div>
                        <div class="col-6"><t:field name="lon" label="field.lon" inputmode="decimal"/></div>
                    </div>
                    <div class="mb-3" id="shop-map-section" data-lat="${sh.location.lat}" data-lon="${sh.location.lon}"
                         data-t-pin="<fmt:message key='shopMap.pin'/>" data-t-moved="<fmt:message key='shopMap.moved'/>"
                         data-t-outside="<fmt:message key='shopMap.outside'/>" data-t-reset="<fmt:message key='shopMap.resetDone'/>">
                        <div class="map-box shop-map" id="shop-map" role="application" aria-label="<fmt:message key='shopMap.aria'/>" hidden></div>
                        <p class="small text-muted mb-1 shop-map-fallback"><fmt:message key="shopMap.fallback"/>
                            <a href="https://www.openstreetmap.org/?mlat=${sh.location.lat}&amp;mlon=${sh.location.lon}#map=17/${sh.location.lat}/${sh.location.lon}" target="_blank" rel="noopener"><fmt:message key="shopMap.openOsm"/></a></p>
                        <button type="button" class="btn btn-soft btn-sm" id="shop-map-load" hidden><i class="bi bi-map" aria-hidden="true"></i><fmt:message key="map.load"/></button>
                        <p class="small text-muted mt-1 mb-1"><fmt:message key="shopMap.hint"/></p>
                        <p class="small mb-0" id="shop-map-status" role="status" aria-live="polite"></p>
                    </div>
                    <c:if test="${needsApproval}">
                        <p class="form-text mb-2"><i class="bi bi-shield-check" aria-hidden="true"></i> <fmt:message key="change.shopHint"/></p>
                        <div class="mb-3">
                            <label class="form-label" for="f-changeNote"><fmt:message key="change.noteLabel"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                            <textarea class="form-control ${not empty errors.changeNote ? 'is-invalid' : ''}" id="f-changeNote" name="changeNote" rows="2" maxlength="500"
                                      placeholder="<fmt:message key='change.notePlaceholder'/>"><c:out value="${form.changeNote}"/></textarea>
                            <t:fieldError name="changeNote"/>
                        </div>
                    </c:if>
                    <div class="d-flex gap-2 flex-wrap align-items-center">
                        <button type="submit" class="btn btn-primary"><fmt:message key="common.save"/></button>
                        <button type="button" class="btn btn-soft" data-use-gps data-status="gps-status"><i class="bi bi-crosshair" aria-hidden="true"></i><fmt:message key="gps.useMine"/></button>
                        <button type="button" class="btn btn-link btn-sm" id="shop-map-reset" hidden><fmt:message key="shopMap.reset"/></button>
                        <span class="small text-muted" id="gps-status" role="status"></span>
                    </div>
                </form>
            </section>

            <section class="sb-card sb-card-body mt-4" aria-labelledby="photos-h" id="photos">
                <h2 class="h4" id="photos-h"><i class="bi bi-image text-brand" aria-hidden="true"></i> <fmt:message key="photos.heading"/></h2>
                <p class="text-muted small"><fmt:message key="photos.text"><fmt:param value="${maxImageMb}"/></fmt:message></p>
                <div class="row g-4">
                    <c:forEach items="${['LOGO', 'COVER']}" var="kind">
                        <c:set var="has" value="${kind == 'LOGO' ? sh.hasLogo : sh.hasCover}"/>
                        <c:set var="ver" value="${kind == 'LOGO' ? sh.logoVersion : sh.coverVersion}"/>
                        <c:set var="lk" value="${fn:toLowerCase(kind)}"/>
                        <div class="${kind == 'LOGO' ? 'col-sm-5' : 'col-sm-7'}">
                            <h3 class="h6"><fmt:message key="photos.${kind}"/></h3>
                            <div class="photo-frame photo-${lk}">
                                <img class="keep" id="pv-${lk}" alt="<fmt:message key='photos.previewAlt.${kind}'/>"
                                     <c:choose><c:when test="${has}">src="${ctx}/media/shop?id=${sh.id}&amp;kind=${lk}&amp;v=${ver}"</c:when><c:otherwise>hidden</c:otherwise></c:choose>>
                                <div class="photo-placeholder" aria-hidden="true"><i class="bi ${kind == 'LOGO' ? 'bi-shop' : 'bi-image'}"></i></div>
                            </div>
                            <form method="post" action="${ctx}/seller/shop" enctype="multipart/form-data" class="mt-2">
                                <t:csrf/>
                                <input type="hidden" name="action" value="image">
                                <input type="hidden" name="kind" value="${kind}">
                                <label class="form-label small mb-1" for="photo-${lk}"><fmt:message key="photos.choose"/></label>
                                <input class="form-control form-control-sm" type="file" id="photo-${lk}" name="photo" accept="image/jpeg,image/png" required
                                       data-image-preview="pv-${lk}" data-image-status="ps-${lk}" data-max-bytes="${maxBytes}"
                                       data-t-type="<fmt:message key='error.image.type'/>"
                                       data-t-size="<fmt:message key='error.image.tooLarge'><fmt:param value='${maxImageMb}'/></fmt:message>"
                                       data-t-ready="<fmt:message key='photos.ready'/>" aria-describedby="ps-${lk} ph-${lk}">
                                <div class="form-text" id="ph-${lk}"><fmt:message key="photos.hint.${kind}"/></div>
                                <p class="small mb-2" id="ps-${lk}" role="status" aria-live="polite"></p>
                                <button type="submit" class="btn btn-primary btn-sm"><i class="bi bi-upload" aria-hidden="true"></i><fmt:message key="${has ? 'photos.replace' : 'photos.upload'}"/></button>
                            </form>
                            <c:if test="${has}">
                                <form method="post" action="${ctx}/seller/shop" class="mt-2" data-confirm="<fmt:message key='photos.removeConfirm.${kind}'/>">
                                    <t:csrf/>
                                    <input type="hidden" name="action" value="removeImage">
                                    <input type="hidden" name="kind" value="${kind}">
                                    <button type="submit" class="btn btn-link btn-sm text-danger p-0"><i class="bi bi-trash" aria-hidden="true"></i><fmt:message key="photos.remove"/></button>
                                </form>
                            </c:if>
                        </div>
                    </c:forEach>
                </div>
            </section>
        </div>

        <div class="col-lg-5">
            <section class="sb-card sb-card-body" aria-labelledby="notif-h">
                <div class="d-flex justify-content-between align-items-center gap-2 mb-2">
                    <h2 class="h5 mb-0" id="notif-h"><i class="bi bi-bell text-brand" aria-hidden="true"></i> <fmt:message key="shop.notifications"/>
                        <c:if test="${unreadCount > 0}"><span class="sb-badge tone-accent ms-1"><fmt:message key="shop.unreadCount"><fmt:param value="${unreadCount}"/></fmt:message></span></c:if></h2>
                    <a class="small text-nowrap" href="${ctx}/account/notifications"><fmt:message key="shop.viewAll"/></a>
                </div>
                <c:choose>
                    <c:when test="${empty recentNotifications}"><p class="small text-muted mb-0"><fmt:message key="notifications.emptyText"/></p></c:when>
                    <c:otherwise>
                        <ul class="list-unstyled mb-0 notif-mini">
                            <c:forEach items="${recentNotifications}" var="n">
                                <li class="${n.read ? '' : 'is-unread'}">
                                    <c:if test="${not n.read}"><span class="visually-hidden"><fmt:message key="notifications.unread"/></span></c:if>
                                    <div class="small"><fmt:message key="${n.messageKey}"><c:forEach items="${n.argList}" var="a"><fmt:param value="${sb:arg(a)}"/></c:forEach></fmt:message></div>
                                    <div class="small text-muted">${sb:dateTime(n.createdAt)}</div>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </section>

            <section class="sb-card sb-card-body mt-4" aria-labelledby="alerts-h">
                <h2 class="h5" id="alerts-h"><i class="bi bi-alarm text-brand" aria-hidden="true"></i> <fmt:message key="shop.alerts"/></h2>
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

            <section class="sb-card sb-card-body mt-4" aria-labelledby="account-h" id="account">
                <h2 class="h5" id="account-h"><i class="bi bi-person text-brand" aria-hidden="true"></i> <fmt:message key="shop.account"/></h2>
                <form method="post" action="${ctx}/seller/shop" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="action" value="profile">
                    <t:field name="fullName" label="field.fullName" required="true" maxlength="100" autocomplete="name"/>
                    <c:if test="${needsApproval}">
                        <p class="form-text mt-n2 mb-2"><i class="bi bi-shield-check" aria-hidden="true"></i> <fmt:message key="change.ownerHint"/></p>
                        <details class="mb-3">
                            <summary class="small text-brand"><fmt:message key="change.addNote"/></summary>
                            <label class="visually-hidden" for="f-changeNote-owner"><fmt:message key="change.noteLabel"/></label>
                            <textarea class="form-control mt-2" id="f-changeNote-owner" name="changeNote" rows="2" maxlength="500"
                                      placeholder="<fmt:message key='change.notePlaceholder'/>"></textarea>
                        </details>
                    </c:if>
                    <t:field name="mobile" label="field.mobile" required="true" maxlength="20" inputmode="tel" autocomplete="tel" hint="account.mobileHint"/>
                    <p class="small mb-3">
                        <c:choose>
                            <c:when test="${seller.emailVerified}"><span class="sb-badge tone-success"><i class="bi bi-patch-check" aria-hidden="true"></i><fmt:message key="shop.emailVerified"/></span></c:when>
                            <c:otherwise><a class="sb-badge tone-warning" href="${ctx}/verify-email"><fmt:message key="shop.verifyEmail"/></a></c:otherwise>
                        </c:choose>
                    </p>
                    <div class="mb-3">
                        <label class="form-label" for="f-email-ro"><fmt:message key="field.email"/></label>
                        <input class="form-control" id="f-email-ro" type="email" value="<c:out value='${seller.email}'/>" readonly aria-describedby="h-email-ro">
                        <div class="form-text" id="h-email-ro"><fmt:message key="account.emailFixed"/></div>
                    </div>
                    <button type="submit" class="btn btn-outline-primary w-100"><fmt:message key="account.saveProfile"/></button>
                </form>
            </section>

            <section class="sb-card sb-card-body mt-4" aria-labelledby="password-h" id="password">
                <h2 class="h5" id="password-h"><i class="bi bi-shield-lock text-brand" aria-hidden="true"></i> <fmt:message key="account.passwordHeading"/></h2>
                <form method="post" action="${ctx}/seller/shop" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="action" value="password">
                    <%-- Hidden username helps password managers update the right entry. --%>
                    <input type="text" name="username" value="<c:out value='${seller.email}'/>" autocomplete="username" hidden>
                    <t:field name="currentPassword" label="field.currentPassword" type="password" required="true" autocomplete="current-password"/>
                    <t:field name="newPassword" label="field.newPassword" type="password" required="true" autocomplete="new-password" hint="field.passwordHint" maxlength="100"/>
                    <t:field name="confirmPassword" label="field.confirmPassword" type="password" required="true" autocomplete="new-password" maxlength="100"/>
                    <button type="submit" class="btn btn-outline-primary w-100"><fmt:message key="account.changePassword"/></button>
                </form>
            </section>
        </div>
    </div>
    <c:if test="${not empty invalidSection}"><span hidden data-focus-section="${invalidSection}"></span></c:if>
</t:page>
