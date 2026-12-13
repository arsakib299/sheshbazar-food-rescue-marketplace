<t:page title="box.title" active="listings">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <nav aria-label="breadcrumb" class="mt-2">
        <ol class="breadcrumb small mb-0">
            <li class="breadcrumb-item"><a href="${ctx}/seller/listings"><fmt:message key="listings.heading"/></a></li>
            <li class="breadcrumb-item active" aria-current="page"><fmt:message key="box.title"/></li>
        </ol>
    </nav>
    <div class="row justify-content-center">
        <div class="col-12 col-lg-8">
            <h1 class="mt-2"><fmt:message key="box.heading"/></h1>
            <p class="text-muted"><fmt:message key="box.sub"/></p>
            <form method="post" action="${ctx}/seller/rescue-box" class="sb-card sb-card-body" novalidate>
                <t:csrf/>
                <t:field name="title" label="box.name" required="true" maxlength="120" placeholder="Bakery Surprise Box"/>
                <div class="mb-3">
                    <label class="form-label" for="f-description"><fmt:message key="box.contents"/> <span class="text-muted small">(<fmt:message key="common.optional"/>)</span></label>
                    <textarea class="form-control" id="f-description" name="description" rows="2" maxlength="500" aria-describedby="h-desc"><c:out value="${form.description}"/></textarea>
                    <div class="form-text" id="h-desc"><fmt:message key="box.contentsHint"/></div>
                </div>
                <div class="row">
                    <div class="col-md mb-3">
                        <label class="form-label" for="f-category"><fmt:message key="products.category"/></label>
                        <select class="form-select ${not empty errors.category ? 'is-invalid' : ''}" id="f-category" name="category" required>
                            <option value=""><fmt:message key="common.choose"/></option>
                            <c:forEach items="${categories}" var="cat"><option value="${cat}" ${form.category == cat.name() ? 'selected' : ''}><fmt:message key="category.${cat}"/></option></c:forEach>
                        </select>
                        <t:fieldError name="category"/>
                    </div>
                    <div class="col-md mb-3">
                        <label class="form-label" for="f-foodType"><fmt:message key="products.foodType"/></label>
                        <select class="form-select ${not empty errors.foodType ? 'is-invalid' : ''}" id="f-foodType" name="foodType" required>
                            <option value=""><fmt:message key="common.choose"/></option>
                            <c:forEach items="${foodTypes}" var="ft"><option value="${ft}" <c:if test="${ft == 'COOKED'}">data-fresh="<fmt:message key='foodType.fresh'/>" data-name="<fmt:message key='foodType.COOKED'/>"</c:if> ${form.foodType == ft.name() ? 'selected' : ''}><fmt:message key="foodType.${ft}"/></option></c:forEach>
                        </select>
                        <t:fieldError name="foodType"/>
                    </div>
                </div>
                <div class="row">
                    <div class="col-6 col-md-4"><t:field name="boxPrice" label="box.price" type="number" min="1" step="0.01" inputmode="decimal" required="true"/></div>
                    <div class="col-6 col-md-4"><t:field name="minValue" label="box.value" type="number" min="1" step="0.01" inputmode="decimal" required="true" hint="box.valueHint"/></div>
                    <div class="col-12 col-md-4"><t:field name="count" label="box.count" type="number" min="1" max="50" inputmode="numeric" required="true"/></div>
                </div>
                <div class="row">
                    <div class="col-md-6"><t:field name="pickupStart" label="product.pickupStart" type="datetime-local" required="true"/></div>
                    <div class="col-md-6"><t:field name="pickupEnd" label="product.pickupEnd" type="datetime-local" required="true"/></div>
                </div>
                <div data-food-only><t:dietPicker selected="${not empty form.dietaryTags ? form.dietaryTags : ''}"/></div>
                <div class="form-check mb-3">
                    <input class="form-check-input" type="checkbox" id="f-repeat" name="repeat" value="on" ${param.repeat == 'on' ? 'checked' : ''}>
                    <label class="form-check-label" for="f-repeat"><strong><fmt:message key="box.repeat"/></strong>
                        <span class="d-block small text-muted"><fmt:message key="box.repeatHint"/></span></label>
                </div>
                <p class="small text-muted"><i class="bi bi-shield-check" aria-hidden="true"></i> <fmt:message key="box.safety"/></p>
                <button type="submit" class="btn btn-accent w-100"><fmt:message key="box.submit"/></button>
            </form>
        </div>
    </div>
</t:page>
