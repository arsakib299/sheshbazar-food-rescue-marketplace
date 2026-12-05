<t:page title="registerCustomer.title">
    <div class="row justify-content-center py-3">
        <div class="col-12 mw-form">
            <div class="sb-card sb-card-body">
                <h1 class="h2 mb-1"><fmt:message key="registerCustomer.heading"/></h1>
                <p class="text-muted"><fmt:message key="registerCustomer.sub"/></p>
                <c:if test="${not empty invitedBy}">
                    <div class="alert alert-success d-flex gap-2 align-items-start" role="status"><i class="bi bi-gift" aria-hidden="true"></i>
                        <span><fmt:message key="invite.invitedBy"><fmt:param><c:out value="${invitedBy.displayName}"/></fmt:param></fmt:message></span></div>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/register" novalidate>
                    <t:csrf/>
                    <t:field name="fullName" label="field.fullName" required="true" autocomplete="name" maxlength="100"/>
                    <div class="row">
                        <div class="col-md-6"><t:field name="mobile" label="field.mobile" type="tel" required="true" autocomplete="tel" inputmode="tel" hint="field.mobileHint" placeholder="01XXXXXXXXX"/></div>
                        <div class="col-md-6"><t:field name="email" label="field.email" type="email" required="true" autocomplete="email" maxlength="150"/></div>
                    </div>
                    <div class="row">
                        <div class="col-md-6"><t:field name="password" label="field.password" type="password" required="true" autocomplete="new-password" hint="field.passwordHint"/></div>
                        <div class="col-md-6"><t:field name="confirmPassword" label="field.confirmPassword" type="password" required="true" autocomplete="new-password"/></div>
                    </div>
                    <p class="small text-muted mb-2"><fmt:message key="register.agree"><fmt:param value="${pageContext.request.contextPath}/terms"/><fmt:param value="${pageContext.request.contextPath}/privacy"/></fmt:message></p>
                    <button type="submit" class="btn btn-primary w-100"><fmt:message key="registerCustomer.submit"/></button>
                </form>
                <p class="small text-muted mt-3 mb-0"><fmt:message key="register.haveAccount"/>
                    <a href="${pageContext.request.contextPath}/login"><fmt:message key="nav.login"/></a></p>
            </div>
        </div>
    </div>
</t:page>
