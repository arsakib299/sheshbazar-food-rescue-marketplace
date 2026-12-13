<t:page title="listingPage.title" active="deals" shareTitle="${l.title}"
        shareImage="${l.hasImage ? '/media/product?id=' += l.imageProductId += '&v=' += l.imageVersion : ''}">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/deals"><fmt:message key="nav.deals"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${l.title}"/></li>
        </ol>
    </nav>
    <div class="row g-4 mt-1">
        <%-- Only a real product photo gets a picture area: no placeholder for photo-less products or rescue boxes. --%>
        <c:set var="photo" value="${l.hasImage and not lowData}"/>
        <c:set var="media" value="${photo}"/>
        <c:if test="${media}">
        <div class="col-lg-6">
            <figure class="mb-0">
                <div class="deal-card">
                    <div class="deal-media has-photo">
                        <img src="${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion}&amp;w=800" srcset="${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion}&amp;w=480 480w, ${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion}&amp;w=800 800w, ${ctx}/media/product?id=${l.imageProductId}&amp;v=${l.imageVersion} 1200w"
                             sizes="(min-width: 992px) 600px, 100vw" alt="<c:out value='${l.title}'/>">
                        <c:if test="${l.discountPercent > 0}"><span class="deal-badge"><fmt:message key="deal.off"><fmt:param value="${l.discountPercent}"/></fmt:message></span></c:if>
                    </div>
                </div>
                <c:if test="${photo and not empty l.imageCredit}">
                    <%-- Attribution required by the photo's free licence (imported demo photos only). --%>
                    <figcaption class="photo-credit"><fmt:message key="photoCredit.by"/>
                        <c:choose><c:when test="${not empty l.imageSourceUrl}"><a href="<c:out value='${l.imageSourceUrl}'/>" target="_blank" rel="noopener noreferrer"><c:out value="${l.imageCredit}"/></a></c:when><c:otherwise><c:out value="${l.imageCredit}"/></c:otherwise></c:choose>
                        <c:if test="${not empty l.imageLicense}"> · <c:choose><c:when test="${not empty l.imageLicenseUrl}"><a href="<c:out value='${l.imageLicenseUrl}'/>" target="_blank" rel="noopener noreferrer license"><c:out value="${l.imageLicense}"/></a></c:when><c:otherwise><c:out value="${l.imageLicense}"/></c:otherwise></c:choose></c:if>
                        · <fmt:message key="photoCredit.source"/></figcaption>
                </c:if>
            </figure>
        </div>
        </c:if>
        <div class="${media ? 'col-lg-6' : 'col-lg-8'}">
            <c:if test="${not media and l.discountPercent > 0}"><span class="deal-badge is-inline mb-2 d-inline-block"><fmt:message key="deal.off"><fmt:param value="${l.discountPercent}"/></fmt:message></span></c:if>
            <h1 class="mb-1"><c:out value="${l.title}"/></h1>
            <p class="deal-shop mb-2">
                <i class="bi bi-shop" aria-hidden="true"></i>
                <a href="${ctx}/shop?id=${l.shop.id}"><c:out value="${l.shop.name}"/></a>
                <c:if test="${l.shop.ratingCount > 0}"><span class="deal-rating ms-1"><i class="bi bi-star-fill" aria-hidden="true"></i> ${l.shop.ratingText}<span class="text-muted"> (${l.shop.ratingCount})</span></span></c:if>
                <span class="ms-1"><t:favouriteButton shopId="${l.shop.id}" saved="${favourite}" back="/listing?id=${l.id}" small="true"/></span>
                <c:if test="${l.shop.verified}"><span class="sb-badge tone-success"><i class="bi bi-patch-check-fill" aria-hidden="true"></i><fmt:message key="shop.verified"/></span></c:if>
                <a class="text-decoration-none" href="${ctx}/shop?id=${l.shop.id}#trust"><t:trustScore trust="${trust}"/></a>
                <t:demoBadge shop="${l.shop}"/>
                <c:if test="${not empty l.distanceKm}"><span>· ${sb:km(l.distanceKm)}</span></c:if>
            </p>
            <c:if test="${not available}">
                <div class="alert alert-warning" role="status"><i class="bi bi-info-circle" aria-hidden="true"></i>
                    <div><fmt:message key="${l.soldOut ? 'listingPage.soldOut' : 'listingPage.unavailable'}"/></div></div>
            </c:if>
            <div class="d-flex align-items-baseline gap-2 flex-wrap mb-2">
                <span class="price-now fs-2">${l.payablePrice}</span>
                <c:if test="${l.discountPercent > 0}">
                    <span class="price-was fs-6"><span class="visually-hidden"><fmt:message key="deal.was"/></span>${l.originalPrice}</span>
                    <span class="sb-badge tone-accent"><fmt:message key="listingPage.save"><fmt:param value="${l.savingsPerUnit}"/></fmt:message></span>
                </c:if>
            </div>
            <c:if test="${l.rescueBox}">
                <p class="mb-2"><fmt:message key="listingPage.boxValue"><fmt:param value="${l.declaredMinimumValue}"/></fmt:message></p>
            </c:if>
            <c:if test="${available}">
                <div class="mb-2"><t:itemExpiry l="${l}" seconds="true"/></div>
                <div class="d-flex gap-2 align-items-center flex-wrap mb-3">
                    <t:countdown end="${l.endsAt}" label="deal.endsIn"/>
                    <span class="small text-muted"><fmt:message key="deal.left"><fmt:param value="${l.stock}"/></fmt:message></span>
                </div>
            </c:if>
            <c:if test="${not empty l.description}"><p><c:out value="${l.description}"/></p></c:if>
            <t:dietBadges tags="${l.dietaryTags}" box="${l.rescueBox}"/>

            <dl class="sb-card sb-card-body dl-tight mb-3">
                <dt><i class="bi bi-clock" aria-hidden="true"></i> <fmt:message key="listingPage.pickup"/></dt>
                <dd>${sb:pickupWindow(l.pickupWindow)}</dd>
                <dt><i class="bi bi-geo-alt" aria-hidden="true"></i> <fmt:message key="listingPage.address"/></dt>
                <dd><c:out value="${l.shop.address}"/> <span class="text-muted">(<c:out value="${l.shop.zoneName}"/>)</span></dd>
                <c:if test="${not l.rescueBox}">
                    <dt><i class="bi bi-calendar-check" aria-hidden="true"></i> <fmt:message key="listingPage.bestBefore"/></dt>
                    <dd>${sb:fullDateTime(l.batch.expiryAt)} · <fmt:message key="foodType.${l.foodType}"/></dd>
                </c:if>
                <dt><i class="bi bi-arrow-counterclockwise" aria-hidden="true"></i> <fmt:message key="listingPage.cancellation"/></dt>
                <dd class="mb-0"><fmt:message key="listingPage.cancellationText"/></dd>
            </dl>

            <t:demoBadge shop="${l.shop}" notice="true"/>
            <fmt:message key="share.dealText" var="dealShareText"><fmt:param value="${l.title}"/><fmt:param value="${l.payablePrice}"/><fmt:param value="${l.shop.name}"/></fmt:message>
            <t:shareButtons link="${requestScope.canonical}" text="${dealShareText}" id="share-deal"/>

            <c:if test="${not empty me and not me.customer}">
                <p class="small text-muted"><i class="bi bi-info-circle" aria-hidden="true"></i> <fmt:message key="deal.staffNote"/></p>
            </c:if>
            <c:if test="${available and (empty me or me.customer)}">
                <form method="post" action="${ctx}/cart" class="sticky-action">
                    <t:csrf/>
                    <input type="hidden" name="action" value="add">
                    <input type="hidden" name="listingId" value="${l.id}">
                    <div class="d-flex gap-2 align-items-end">
                        <div>
                            <label class="form-label small" for="qty"><fmt:message key="common.qty"/></label>
                            <select class="form-select" id="qty" name="qty">
                                <c:forEach begin="1" end="${l.stock < 10 ? l.stock : 10}" var="n"><option value="${n}">${n}</option></c:forEach>
                            </select>
                        </div>
                        <button type="submit" class="btn btn-primary btn-lg flex-grow-1" id="reserve-btn"><i class="bi bi-bag-plus" aria-hidden="true"></i><fmt:message key="deal.reserve"/></button>
                    </div>
                </form>
            </c:if>

            <c:if test="${not empty me and me.customer}">
                <details class="mt-4">
                    <summary class="small text-muted"><i class="bi bi-flag" aria-hidden="true"></i> <fmt:message key="report.link"/></summary>
                    <form method="post" action="${ctx}/customer/report" class="sb-card sb-card-body mt-2" novalidate>
                        <t:csrf/>
                        <input type="hidden" name="listingId" value="${l.id}">
                        <fieldset class="mb-2">
                            <legend class="form-label"><fmt:message key="report.reason"/></legend>
                            <c:forEach items="${reasons}" var="r" varStatus="st">
                                <div class="form-check"><input class="form-check-input" type="radio" name="reason" id="r-${r}" value="${r}" ${st.first ? 'checked' : ''}>
                                    <label class="form-check-label" for="r-${r}"><fmt:message key="reportReason.${r}"/></label></div>
                            </c:forEach>
                        </fieldset>
                        <label class="form-label" for="details"><fmt:message key="report.details"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                        <textarea class="form-control mb-2" id="details" name="details" rows="2" maxlength="500"></textarea>
                        <button class="btn btn-outline-danger btn-sm" type="submit"><fmt:message key="report.submit"/></button>
                    </form>
                </details>
            </c:if>
        </div>
    </div>
</t:page>
