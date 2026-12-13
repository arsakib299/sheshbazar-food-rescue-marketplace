<t:page title="relist.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/seller/listings"><fmt:message key="listings.heading"/></a></li>
            <li class="breadcrumb-item"><a href="${ctx}/seller/listing?id=${template.id}"><c:out value="${template.title}"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><fmt:message key="relist.title"/></li>
        </ol>
    </nav>
    <div class="row justify-content-center">
        <div class="col-12 mw-form">
            <h1 class="mt-2"><i class="bi bi-arrow-repeat text-brand" aria-hidden="true"></i> <fmt:message key="relist.heading"/></h1>
            <div class="sb-card sb-card-body mb-3">
                <strong><c:out value="${template.title}"/></strong>
                <div class="small text-muted"><fmt:message key="foodType.${template.foodType}"/> · ${template.originalPrice}
                    (<fmt:message key="products.floorShort"/> ${template.floorPrice})</div>
                <p class="small mb-0 mt-2"><fmt:message key="relist.note"/></p>
            </div>
            <form method="post" action="${ctx}/seller/relist?id=${template.id}" class="sb-card sb-card-body" novalidate>
                <t:csrf/>
                <div class="row">
                    <div class="col-7"><t:field name="batchNumber" label="product.batchNumber" required="true" maxlength="40"/></div>
                    <div class="col-5"><t:field name="quantity" label="product.quantity" type="number" min="1" max="10000" inputmode="numeric" required="true"/></div>
                </div>
                <c:choose>
                    <c:when test="${template.foodType == 'COOKED'}"><t:cookedTime/></c:when>
                    <c:otherwise><t:printedDate/></c:otherwise>
                </c:choose>
                <t:field name="expiryAt" label="product.expiryAt" type="datetime-local" required="true" hint="${template.foodType == 'COOKED' ? 'cooked.exactHint' : 'product.expiryHint'}"/>
                <div class="row">
                    <div class="col-sm-6"><t:field name="pickupStart" label="product.pickupStart" type="datetime-local" required="true"/></div>
                    <div class="col-sm-6"><t:field name="pickupEnd" label="product.pickupEnd" type="datetime-local" required="true" hint="product.pickupHint"/></div>
                </div>
                <button type="submit" class="btn btn-primary w-100"><fmt:message key="relist.submit"/></button>
            </form>
        </div>
    </div>
</t:page>
