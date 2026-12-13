<t:page title="donate.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/seller/donations"><fmt:message key="donations.title"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><fmt:message key="donate.title"/></li>
        </ol>
    </nav>
    <div class="row justify-content-center">
        <div class="col-12 col-lg-8">
            <h1 class="mt-2"><fmt:message key="donate.chooseHeading"/></h1>
            <p class="text-muted"><fmt:message key="donate.chooseSub"/></p>
            <c:choose>
                <c:when test="${empty plans}">
                    <t:empty icon="box2-heart" title="donate.chooseEmpty" text="donate.chooseEmptyText" href="/seller/products" action="listings.publishBatch"/>
                </c:when>
                <c:otherwise>
                    <div class="sb-card sb-card-body py-1">
                        <c:forEach items="${plans}" var="p">
                            <div class="action-row">
                                <div class="prod-line min-w-0">
                                    <t:thumb productId="${p.listing.imageProductId}" version="${p.listing.imageVersion}" size="sm"/>
                                    <div>
                                        <strong><c:out value="${p.listing.title}"/></strong>
                                        <div class="small text-muted"><fmt:message key="donate.inStock"><fmt:param value="${p.listing.stock}"/></fmt:message>
                                            · <fmt:message key="donations.collectBy"><fmt:param value="${sb:dateTime(p.latest)}"/></fmt:message></div>
                                    </div>
                                </div>
                                <a class="btn btn-sm btn-primary" href="${ctx}/seller/donate?listing=${p.listing.id}"><fmt:message key="donate.short"/><span class="visually-hidden">: <c:out value="${p.listing.title}"/></span></a>
                            </div>
                        </c:forEach>
                    </div>
                    <p class="small text-muted mt-2"><fmt:message key="donate.chooseNote"/></p>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</t:page>
