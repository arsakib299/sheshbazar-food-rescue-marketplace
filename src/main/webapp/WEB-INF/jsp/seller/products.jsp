<t:page title="products.title" active="products">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <h1><fmt:message key="products.heading"/></h1>
        <a class="btn btn-primary" href="#add-product"><i class="bi bi-plus-lg" aria-hidden="true"></i><fmt:message key="products.add"/></a>
    </div>

    <t:barcodeScan/>
    <c:choose>
        <c:when test="${empty products}">
            <t:empty icon="box-seam" title="products.emptyTitle" text="products.emptyText"/>
        </c:when>
        <c:otherwise>
            <div class="sb-card">
                <div class="table-responsive">
                    <table class="table sb-table">
                        <caption class="visually-hidden"><fmt:message key="products.heading"/></caption>
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="products.product"/></th>
                            <th scope="col"><fmt:message key="products.foodType"/></th>
                            <th scope="col"><fmt:message key="products.price"/></th>
                            <th scope="col"><fmt:message key="products.stock"/></th>
                            <th scope="col"><fmt:message key="products.nextExpiry"/></th>
                            <th scope="col"><span class="visually-hidden"><fmt:message key="common.actions"/></span></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${products}" var="p">
                            <c:set var="next" value="${null}"/>
                            <c:forEach items="${p.batches}" var="b">
                                <c:if test="${empty next and (b.status == 'ACTIVE' or b.status == 'PAUSED')}"><c:set var="next" value="${b}"/></c:if>
                            </c:forEach>
                            <tr class="${p.active ? '' : 'text-muted'}">
                                <td><div class="prod-line"><t:thumb productId="${p.id}" version="${p.imageVersion}" size="sm"/><div>
                                    <a class="fw-semibold" href="${ctx}/seller/product?id=${p.id}"><c:out value="${p.name}"/></a>
                                    <div class="small text-muted"><c:out value="${p.unit}"/> · <fmt:message key="category.${p.category}"/>
                                        <c:if test="${not p.active}"> · <fmt:message key="products.archived"/></c:if></div>
                                </div></div></td>
                                <td><fmt:message key="foodType.${p.foodType}"/></td>
                                <td class="nowrap">${p.originalPrice}<div class="small text-muted"><fmt:message key="products.floorShort"/> ${p.floorPrice}</div></td>
                                <td>${p.totalStock}</td>
                                <td>
                                    <c:choose>
                                        <c:when test="${not empty next}"><t:countdown end="${next.expiryAt}"/></c:when>
                                        <c:otherwise><span class="text-muted small"><fmt:message key="products.noBatches"/></span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="text-end"><a class="btn btn-sm btn-soft" href="${ctx}/seller/product?id=${p.id}"><fmt:message key="products.manage"/></a></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </c:otherwise>
    </c:choose>

    <section class="sb-card sb-card-body mt-4 mw-form" id="add-product" aria-labelledby="add-h" tabindex="-1">
        <h2 class="h4" id="add-h"><fmt:message key="products.add"/></h2>
        <p class="text-muted small"><fmt:message key="products.addText"/></p>
        <c:if test="${openForm}"><span data-focus-section="add-h" hidden></span></c:if>
        <form method="post" action="${ctx}/seller/products" enctype="multipart/form-data" novalidate>
            <t:csrf/>
            <p class="fw-semibold" data-scan-note hidden></p>
            <t:field name="name" label="products.name" required="true" maxlength="120"/>
            <t:field name="barcode" label="barcode.label" inputmode="numeric" maxlength="18" hint="barcode.hint"/>
            <div class="row">
                <div class="col-md mb-3">
                    <label class="form-label" for="f-category"><fmt:message key="products.category"/> <span class="text-danger" aria-hidden="true">*</span></label>
                    <select class="form-select ${not empty errors.category ? 'is-invalid' : ''}" id="f-category" name="category" required aria-describedby="h-category">
                        <option value=""><fmt:message key="common.choose"/></option>
                        <c:forEach items="${categories}" var="cat">
                            <option value="${cat}" ${form.category == cat.name() ? 'selected' : ''}><fmt:message key="category.${cat}"/></option>
                        </c:forEach>
                    </select>
                    <div class="form-text" id="h-category"><fmt:message key="products.notAllowed"/></div>
                    <t:fieldError name="category"/>
                </div>
                <div class="col-md mb-3">
                    <label class="form-label" for="f-foodType"><fmt:message key="products.foodType"/> <span class="text-danger" aria-hidden="true">*</span></label>
                    <select class="form-select ${not empty errors.foodType ? 'is-invalid' : ''}" id="f-foodType" name="foodType" required aria-describedby="h-foodType">
                        <option value=""><fmt:message key="common.choose"/></option>
                        <c:forEach items="${foodTypes}" var="ft">
                            <option value="${ft}" <c:if test="${ft == 'COOKED'}">data-fresh="<fmt:message key='foodType.fresh'/>" data-name="<fmt:message key='foodType.COOKED'/>"</c:if> ${form.foodType == ft.name() ? 'selected' : ''}><fmt:message key="foodType.${ft}"/></option>
                        </c:forEach>
                    </select>
                    <div class="form-text" id="h-foodType"><fmt:message key="products.foodTypeHint"/></div>
                    <t:fieldError name="foodType"/>
                </div>
            </div>
            <div class="row">
                <div class="col-md-4"><t:field name="unit" label="products.unit" required="true" maxlength="40" placeholder="1 piece / 500 g"/></div>
                <div class="col-6 col-md-4"><t:field name="originalPrice" label="products.originalPrice" type="number" min="1" step="0.01" inputmode="decimal" required="true"/></div>
                <div class="col-6 col-md-4"><t:field name="floorPrice" label="products.floorPrice" type="number" min="0" step="0.01" inputmode="decimal" required="true" hint="products.floorHint"/></div>
            </div>
            <section class="border-top border-bottom pt-3 mb-3" aria-labelledby="stock-h">
                <h3 class="h5 fw-semibold mb-1" id="stock-h"><fmt:message key="products.stockNow"/></h3>
                <p class="form-text mt-0"><fmt:message key="products.stockNowText"/></p>
                <t:field name="quantity" label="products.howMany" type="number" min="1" max="10000" inputmode="numeric" required="true"/>
                <div data-expiry-for="OTHER">
                    <t:printedDate typed="${form.expiryAt}"/>
                    <t:field name="expiryAt" label="product.expiryAt" type="datetime-local" required="true" hint="product.expiryHint"/>
                </div>
                <div data-expiry-for="COOKED">
                    <t:cookedTime/>
                </div>
            </section>
            <div class="mb-3">
                <label class="form-label" for="f-description"><fmt:message key="products.description"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                <textarea class="form-control" id="f-description" name="description" rows="2" maxlength="500"><c:out value="${form.description}"/></textarea>
            </div>
            <fieldset class="mb-3">
                <legend class="form-label mb-1"><fmt:message key="productPhoto.label"/> <span class="text-muted small fw-normal">(<fmt:message key="common.optional"/>)</span></legend>
                <div class="row g-3 align-items-start">
                    <div class="col-5 col-sm-4">
                        <div class="photo-frame photo-product">
                            <img class="keep" id="pv-new-product" alt="<fmt:message key='productPhoto.previewAlt'/>" hidden>
                            <div class="photo-placeholder" aria-hidden="true"><i class="bi bi-image"></i></div>
                        </div>
                    </div>
                    <div class="col-7 col-sm-8">
                        <label class="visually-hidden" for="photo-new-product"><fmt:message key="photos.choose"/></label>
                        <input class="form-control form-control-sm ${not empty errors.photo ? 'is-invalid' : ''}" type="file" id="photo-new-product" name="photo"
                               accept="image/jpeg,image/png" data-image-optional
                               data-image-preview="pv-new-product" data-image-status="ps-new-product" data-max-bytes="${maxBytes}"
                               data-t-type="<fmt:message key='error.image.type'/>"
                               data-t-size="<fmt:message key='error.image.tooLarge'><fmt:param value='${maxImageMb}'/></fmt:message>"
                               data-t-ready="<fmt:message key='productPhoto.ready'/>" aria-describedby="ph-new-product ps-new-product">
                        <div class="form-text" id="ph-new-product"><fmt:message key="productPhoto.hint"><fmt:param value="${maxImageMb}"/></fmt:message></div>
                        <t:fieldError name="photo"/>
                        <p class="small mb-1" id="ps-new-product" role="status" aria-live="polite"></p>
                        <button type="button" class="btn btn-link btn-sm text-danger p-0" data-image-clear="photo-new-product" hidden><i class="bi bi-x-lg" aria-hidden="true"></i><fmt:message key="productPhoto.clear"/></button>
                    </div>
                </div>
            </fieldset>
            <div data-food-only><t:dietPicker selected="${form.dietaryTags}"/></div>
            <button type="submit" class="btn btn-primary"><fmt:message key="products.save"/></button>
        </form>
    </section>
</t:page>
