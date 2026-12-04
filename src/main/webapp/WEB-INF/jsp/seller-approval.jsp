<t:page title="sellerApproval.title">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center py-3 py-md-4">
        <div class="col-12 col-lg-8">
            <c:choose>
                <c:when test="${invalid}">
                    <div class="sb-card sb-card-body">
                        <h1 class="h3"><i class="bi bi-link-45deg text-danger" aria-hidden="true"></i> <fmt:message key="sellerApproval.invalid"/></h1>
                        <p class="text-muted mb-3"><fmt:message key="sellerApproval.invalidText"/></p>
                        <a class="btn btn-primary" href="${ctx}/admin/sellers?status=PENDING"><fmt:message key="sellerApproval.openPanel"/></a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="sb-card sb-card-body">
                        <div class="page-head mb-2">
                            <h1 class="h3 mb-0"><c:out value="${s.shop.name}"/></h1>
                            <t:status value="${s.status}" prefix="status.seller"/>
                        </div>
                        <c:if test="${approved}">
                            <div class="alert alert-success" role="status"><i class="bi bi-check2-circle" aria-hidden="true"></i>
                                <div><fmt:message key="sellerApproval.done"/></div></div>
                        </c:if>
                        <c:if test="${not empty errorKey}">
                            <div class="alert alert-danger" role="alert"><i class="bi bi-exclamation-triangle" aria-hidden="true"></i>
                                <div><fmt:message key="${errorKey}"/></div></div>
                        </c:if>
                        <dl class="row dl-tight mb-3">
                            <dt class="col-sm-4"><fmt:message key="adminSellers.owner"/></dt><dd class="col-sm-8"><c:out value="${s.fullName}"/></dd>
                            <dt class="col-sm-4"><fmt:message key="field.email"/></dt>
                            <dd class="col-sm-8"><c:out value="${s.email}"/>
                                <span class="sb-badge ${s.emailVerified ? 'tone-success' : 'tone-danger'}"><fmt:message key="${s.emailVerified ? 'shop.emailVerified' : 'adminSellers.emailUnverified'}"/></span></dd>
                            <dt class="col-sm-4"><fmt:message key="field.mobile"/></dt><dd class="col-sm-8"><c:out value="${s.mobile}"/></dd>
                            <dt class="col-sm-4"><fmt:message key="field.shopCategory"/></dt><dd class="col-sm-8"><fmt:message key="shopCategory.${s.shop.category}"/></dd>
                            <dt class="col-sm-4"><fmt:message key="field.shopAddress"/></dt>
                            <dd class="col-sm-8"><c:out value="${s.shop.address}"/>, <c:out value="${s.shop.area}"/>, <c:out value="${s.shop.district}"/>, <c:out value="${s.shop.division}"/></dd>
                            <dt class="col-sm-4"><fmt:message key="field.zone"/></dt><dd class="col-sm-8"><c:out value="${s.shop.zoneName}"/></dd>
                            <dt class="col-sm-4"><fmt:message key="adminSeller.registered"/></dt><dd class="col-sm-8">${sb:fullDateTime(s.createdAt)}</dd>
                        </dl>
                        <c:choose>
                            <c:when test="${s.status == 'PENDING' and s.emailVerified}">
                                <form method="post" action="${ctx}/seller-approval">
                                    <t:csrf/>
                                    <input type="hidden" name="t" value="<c:out value='${token}'/>">
                                    <button class="btn btn-primary btn-lg w-100" type="submit"><i class="bi bi-check2-circle" aria-hidden="true"></i><fmt:message key="decision.APPROVE"/></button>
                                </form>
                                <p class="small text-muted mt-2 mb-0"><fmt:message key="sellerApproval.hint"/></p>
                            </c:when>
                            <c:when test="${s.status == 'PENDING'}">
                                <p class="mb-0"><fmt:message key="adminSeller.needsEmail"/></p>
                            </c:when>
                            <c:when test="${not approved}">
                                <p class="mb-0"><fmt:message key="sellerApproval.alreadyDecided"/></p>
                            </c:when>
                        </c:choose>
                        <a class="btn btn-link px-0 mt-2" href="${ctx}/admin/seller?id=${s.id}"><fmt:message key="sellerApproval.openPanel"/></a>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</t:page>
