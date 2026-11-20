<t:page title="product.title" active="products">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/seller/products"><fmt:message key="products.heading"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${product.name}"/></li>
        </ol>
    </nav>
    <div class="page-head">
        <div>
            <h1><c:out value="${product.name}"/></h1>
            <p class="text-muted mb-0"><c:out value="${product.unit}"/> · <fmt:message key="category.${product.category}"/> · <fmt:message key="foodType.${product.foodType}"/>
                · ${product.originalPrice} (<fmt:message key="products.floorShort"/> ${product.floorPrice})</p>
        </div>
        <form method="post" action="${ctx}/seller/product?id=${product.id}">
            <t:csrf/>
            <c:choose>
                <c:when test="${product.active}"><button class="btn btn-sm btn-outline-primary" name="action" value="archive"><i class="bi bi-archive" aria-hidden="true"></i><fmt:message key="product.archive"/></button></c:when>
                <c:otherwise><button class="btn btn-sm btn-primary" name="action" value="restore"><fmt:message key="product.restore"/></button></c:otherwise>
            </c:choose>
        </form>
    </div>
    <c:if test="${not empty product.description}"><p><c:out value="${product.description}"/></p></c:if>

    <div class="row g-4">
        <div class="col-lg-8">
            <section class="sb-card" aria-labelledby="batches-h">
                <div class="sb-card-body pb-2"><h2 class="h4 mb-0" id="batches-h"><fmt:message key="product.batches"/></h2>
                    <p class="small text-muted mb-0"><fmt:message key="product.batchesText"/></p></div>
                <c:choose>
                    <c:when test="${empty product.batches}">
                        <div class="sb-card-body pt-2"><t:empty icon="calendar-x" title="product.noBatchesTitle" text="product.noBatchesText"/></div>
                    </c:when>
                    <c:otherwise>
                        <ul class="list-unstyled mb-0">
                            <c:forEach items="${product.batches}" var="b">
                                <c:set var="state" value="${b.expiryStateAt(now, buffer)}"/>
                                <li class="sb-card-body border-top">
                                    <div class="d-flex justify-content-between flex-wrap gap-2">
                                        <div>
                                            <strong><fmt:message key="product.batch"/> <c:out value="${b.batchNumber}"/></strong>
                                            <span class="sb-badge tone-${state.tone}"><fmt:message key="expiry.${state}"/></span>
                                            <c:if test="${b.status != 'ACTIVE'}"><t:status value="${b.status}" prefix="status.batch"/></c:if>
                                            <div class="small text-muted"><fmt:message key="product.qtyOf"><fmt:param value="${b.quantity}"/><fmt:param value="${b.initialQuantity}"/></fmt:message>
                                                · <fmt:message key="product.expires"/> ${sb:dateTime(b.expiryAt)}</div>
                                        </div>
                                        <div class="d-flex align-items-start gap-2">
                                            <c:if test="${b.status == 'ACTIVE' or b.status == 'PAUSED'}"><t:countdown end="${b.expiryAt}"/></c:if>
                                        </div>
                                    </div>
                                    <c:choose>
                                        <c:when test="${not empty b.listingId}">
                                            <a class="btn btn-sm btn-soft mt-2" href="${ctx}/seller/listing?id=${b.listingId}"><i class="bi bi-tag" aria-hidden="true"></i><fmt:message key="product.manageListing"/></a>
                                        </c:when>
                                        <c:when test="${b.status == 'ACTIVE' and b.quantity > 0 and (state == 'FRESH' or state == 'SOON' or state == 'CRITICAL')}">
                                            <details class="mt-2" ${failedAction == 'publish' and failedBatch == b.id.toString() ? 'open' : ''}>
                                                <summary class="btn btn-sm btn-primary"><i class="bi bi-megaphone" aria-hidden="true"></i><fmt:message key="product.publish"/></summary>
                                                <form method="post" action="${ctx}/seller/product?id=${product.id}" class="row g-2 mt-1" novalidate>
                                                    <t:csrf/>
                                                    <input type="hidden" name="action" value="publish">
                                                    <input type="hidden" name="batchId" value="${b.id}">
                                                    <c:set var="isFailed" value="${failedAction == 'publish' and failedBatch == b.id.toString()}"/>
                                                    <div class="col-sm-6"><t:field name="pickupStart" label="product.pickupStart" type="datetime-local" required="true"
                                                                                   idSuffix="-${b.id}" noErrors="${not isFailed}" value="${isFailed ? form.pickupStart : defaultStart}"/></div>
                                                    <div class="col-sm-6"><t:field name="pickupEnd" label="product.pickupEnd" type="datetime-local" required="true"
                                                                                   idSuffix="-${b.id}" noErrors="${not isFailed}" value="${isFailed ? form.pickupEnd : defaultEnd[b.id]}" hint="product.pickupHint"/></div>
                                                    <div class="col-12"><button type="submit" class="btn btn-primary"><fmt:message key="product.publishNow"/></button></div>
                                                </form>
                                            </details>
                                        </c:when>
                                    </c:choose>
                                    <c:if test="${b.status == 'ACTIVE' or b.status == 'PAUSED'}">
                                        <form method="post" action="${ctx}/seller/product?id=${product.id}" class="d-inline"
                                              data-confirm="<fmt:message key='product.removeConfirm'/>">
                                            <t:csrf/>
                                            <input type="hidden" name="batchId" value="${b.id}">
                                            <button class="btn btn-sm btn-link text-danger mt-2" name="action" value="removeBatch"><fmt:message key="product.removeBatch"/></button>
                                        </form>
                                    </c:if>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </section>
        </div>
        <div class="col-lg-4">
            <section class="sb-card sb-card-body" aria-labelledby="addbatch-h">
                <h2 class="h4" id="addbatch-h"><fmt:message key="product.addBatch"/></h2>
                <form method="post" action="${ctx}/seller/product?id=${product.id}" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="action" value="addBatch">
                    <t:field name="batchNumber" label="product.batchNumber" required="true" maxlength="40" placeholder="B-1001" noErrors="${failedAction != 'addBatch'}"/>
                    <t:field name="quantity" label="product.quantity" type="number" min="1" max="10000" inputmode="numeric" required="true" noErrors="${failedAction != 'addBatch'}"/>
                    <t:field name="expiryAt" label="product.expiryAt" type="datetime-local" required="true" hint="product.expiryHint"
                             value="${failedAction == 'addBatch' ? form.expiryAt : defaultExpiry}" noErrors="${failedAction != 'addBatch'}"/>
                    <button type="submit" class="btn btn-primary w-100"><fmt:message key="product.addBatchSubmit"/></button>
                </form>
            </section>
        </div>
    </div>
</t:page>
