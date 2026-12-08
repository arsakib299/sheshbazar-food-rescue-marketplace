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

            <section class="sb-card sb-card-body mt-4" aria-labelledby="pedit-h" id="product-edit">
                <h2 class="h4" id="pedit-h"><i class="bi bi-pencil-square text-brand" aria-hidden="true"></i> <fmt:message key="change.productHeading"/></h2>
                <c:if test="${not empty pendingChange}">
                    <div class="change-pending mb-3" role="status">
                        <p class="mb-2"><i class="bi bi-hourglass-split" aria-hidden="true"></i> <strong><fmt:message key="change.pendingTitle"/></strong>
                            <span class="small text-muted">· ${sb:dateTime(pendingChange.createdAt)}</span></p>
                        <p class="small mb-2"><fmt:message key="change.pendingText"/></p>
                        <t:changeTable request="${pendingChange}"/>
                        <form method="post" action="${ctx}/seller/product?id=${product.id}" class="mt-2">
                            <t:csrf/>
                            <input type="hidden" name="requestId" value="${pendingChange.id}">
                            <button class="btn btn-sm btn-link text-danger px-0" name="action" value="cancelChange"><fmt:message key="change.cancel"/></button>
                        </form>
                    </div>
                </c:if>
                <details ${failedAction == 'edit' ? 'open' : ''}>
                    <summary class="btn btn-sm btn-soft"><fmt:message key="${empty pendingChange ? 'change.productOpen' : 'change.productOpenAgain'}"/></summary>
                    <p class="small text-muted mt-2"><fmt:message key="${needsApproval ? 'change.productHintApproval' : 'change.productHintDirect'}"/></p>
                    <form method="post" action="${ctx}/seller/product?id=${product.id}" novalidate>
                        <t:csrf/>
                        <input type="hidden" name="action" value="edit">
                        <t:field name="name" label="products.name" required="true" maxlength="120" value="${edit.name}"/>
                        <div class="mb-3">
                            <label class="form-label" for="f-description"><fmt:message key="products.description"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                            <textarea class="form-control ${not empty errors.description ? 'is-invalid' : ''}" id="f-description" name="description" rows="2" maxlength="500"><c:out value="${edit.description}"/></textarea>
                            <t:fieldError name="description"/>
                        </div>
                        <div class="row">
                            <div class="col-md-6 mb-3">
                                <label class="form-label" for="f-category"><fmt:message key="products.category"/> <span class="text-danger" aria-hidden="true">*</span></label>
                                <select class="form-select ${not empty errors.category ? 'is-invalid' : ''}" id="f-category" name="category" required>
                                    <c:forEach items="${categories}" var="cat">
                                        <option value="${cat}" ${edit.category == cat.name() ? 'selected' : ''}><fmt:message key="category.${cat}"/></option>
                                    </c:forEach>
                                </select>
                                <t:fieldError name="category"/>
                            </div>
                            <div class="col-md-6 mb-3">
                                <label class="form-label" for="f-foodType"><fmt:message key="products.foodType"/> <span class="text-danger" aria-hidden="true">*</span></label>
                                <select class="form-select ${not empty errors.foodType ? 'is-invalid' : ''}" id="f-foodType" name="foodType" required>
                                    <c:forEach items="${foodTypes}" var="ft">
                                        <option value="${ft}" ${edit.foodType == ft.name() ? 'selected' : ''}><fmt:message key="foodType.${ft}"/></option>
                                    </c:forEach>
                                </select>
                                <t:fieldError name="foodType"/>
                            </div>
                        </div>
                        <div class="row">
                            <div class="col-md-4"><t:field name="unit" label="products.unit" required="true" maxlength="40" value="${edit.unit}"/></div>
                            <div class="col-6 col-md-4"><t:field name="originalPrice" label="products.originalPrice" type="number" min="1" step="0.01" inputmode="decimal" required="true" value="${edit.originalPrice}"/></div>
                            <div class="col-6 col-md-4"><t:field name="floorPrice" label="products.floorPrice" type="number" min="0" step="0.01" inputmode="decimal" required="true" value="${edit.floorPrice}" hint="products.floorHint"/></div>
                        </div>
                        <p class="small text-muted mt-n2"><fmt:message key="change.priceHint"/></p>
                        <c:if test="${needsApproval}">
                            <div class="mb-3">
                                <label class="form-label" for="f-changeNote"><fmt:message key="change.noteLabel"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                                <textarea class="form-control ${not empty errors.changeNote ? 'is-invalid' : ''}" id="f-changeNote" name="changeNote" rows="2" maxlength="500"
                                          placeholder="<fmt:message key='change.notePlaceholder'/>"><c:out value="${edit.changeNote}"/></textarea>
                                <t:fieldError name="changeNote"/>
                            </div>
                        </c:if>
                        <button type="submit" class="btn btn-primary"><fmt:message key="${needsApproval ? 'change.submitApproval' : 'common.save'}"/></button>
                    </form>
                </details>
            </section>
        </div>
        <div class="col-lg-4">
            <section class="sb-card sb-card-body mb-4" aria-labelledby="pdiet-h" id="product-diet">
                <h2 class="h5" id="pdiet-h"><i class="bi bi-flower1 text-brand" aria-hidden="true"></i> <fmt:message key="diet.heading"/></h2>
                <form method="post" action="${ctx}/seller/product">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${product.id}">
                    <input type="hidden" name="action" value="diet">
                    <t:dietPicker selected="${failedAction == 'diet' ? dietCsv : product.dietaryTags.toDb()}"/>
                    <button type="submit" class="btn btn-outline-primary btn-sm"><fmt:message key="diet.save"/></button>
                </form>
            </section>
            <section class="sb-card sb-card-body mb-4" aria-labelledby="pphoto-h" id="product-photo">
                <h2 class="h5" id="pphoto-h"><i class="bi bi-image text-brand" aria-hidden="true"></i> <fmt:message key="productPhoto.heading"/></h2>
                <div class="photo-frame photo-product">
                    <img class="keep" id="pv-product" alt="<c:out value='${product.name}'/>"
                         <c:choose><c:when test="${product.hasImage}">src="${ctx}/media/product?id=${product.id}&amp;v=${product.imageVersion}"</c:when><c:otherwise>hidden</c:otherwise></c:choose>>
                    <div class="photo-placeholder" aria-hidden="true"><i class="bi bi-image"></i></div>
                </div>
                <c:if test="${not product.hasImage}"><p class="small text-muted mt-2 mb-0"><fmt:message key="productPhoto.none"/></p></c:if>
                <form method="post" action="${ctx}/seller/product?id=${product.id}" enctype="multipart/form-data" class="mt-2">
                    <t:csrf/>
                    <input type="hidden" name="action" value="image">
                    <label class="form-label small mb-1" for="photo-product"><fmt:message key="photos.choose"/></label>
                    <input class="form-control form-control-sm" type="file" id="photo-product" name="photo" accept="image/jpeg,image/png" required
                           data-image-preview="pv-product" data-image-status="ps-product" data-max-bytes="${maxBytes}"
                           data-t-type="<fmt:message key='error.image.type'/>"
                           data-t-size="<fmt:message key='error.image.tooLarge'><fmt:param value='${maxImageMb}'/></fmt:message>"
                           data-t-ready="<fmt:message key='photos.ready'/>" aria-describedby="ph-product ps-product">
                    <div class="form-text" id="ph-product"><fmt:message key="productPhoto.hint"><fmt:param value="${maxImageMb}"/></fmt:message></div>
                    <p class="small mb-2" id="ps-product" role="status" aria-live="polite"></p>
                    <button type="submit" class="btn btn-primary btn-sm"><i class="bi bi-upload" aria-hidden="true"></i><fmt:message key="${product.hasImage ? 'photos.replace' : 'photos.upload'}"/></button>
                </form>
                <c:if test="${product.hasImage}">
                    <form method="post" action="${ctx}/seller/product?id=${product.id}" class="mt-2" data-confirm="<fmt:message key='productPhoto.removeConfirm'/>">
                        <t:csrf/>
                        <input type="hidden" name="action" value="removeImage">
                        <button type="submit" class="btn btn-link btn-sm text-danger p-0"><i class="bi bi-trash" aria-hidden="true"></i><fmt:message key="photos.remove"/></button>
                    </form>
                </c:if>
            </section>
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
