<t:page title="login.title">
    <div class="row justify-content-center py-3 py-md-5">
        <div class="col-12 mw-narrow">
            <div class="sb-card sb-card-body">
                <h1 class="h2 mb-1"><fmt:message key="${as == 'SELLER' ? 'login.sellerHeading' : 'login.heading'}"/></h1>
                <p class="text-muted"><fmt:message key="login.sub"/></p>
                <c:if test="${not empty loginError}">
                    <div class="alert alert-danger" role="alert"><i class="bi bi-exclamation-octagon" aria-hidden="true"></i>
                        <div><fmt:message key="${loginError.messageKey}"><c:forEach items="${loginError.args}" var="a"><fmt:param value="${sb:arg(a)}"/></c:forEach></fmt:message></div>
                    </div>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/login" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="next" value="<c:out value='${next}'/>">
                    <input type="hidden" name="as" value="<c:out value='${as}'/>">
                    <t:field name="identifier" label="login.identifier" value="${identifier}" required="true"
                             autocomplete="username" hint="login.identifierHint"/>
                    <t:field name="password" label="field.password" type="password" required="true" autocomplete="current-password"/>
                    <button type="submit" class="btn btn-primary w-100"><fmt:message key="login.submit"/></button>
                    <p class="text-end small mt-2 mb-0"><a href="${pageContext.request.contextPath}/forgot-password"><fmt:message key="login.forgot"/></a></p>
                </form>
                <hr>
                <p class="mb-2 small"><fmt:message key="login.noAccount"/></p>
                <div class="d-grid gap-2">
                    <a class="btn btn-soft" href="${pageContext.request.contextPath}/register"><i class="bi bi-person-plus" aria-hidden="true"></i><fmt:message key="login.registerCustomer"/></a>
                    <a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/register/seller"><i class="bi bi-shop" aria-hidden="true"></i><fmt:message key="login.registerSeller"/></a>
                </div>
            </div>
            <p class="text-center small text-muted mt-3"><a href="${pageContext.request.contextPath}/home"><fmt:message key="login.browseGuest"/></a></p>
        </div>
    </div>
</t:page>
