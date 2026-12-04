<t:page title="adminLogin.title">
    <div class="row justify-content-center py-3 py-md-5">
        <div class="col-12 mw-narrow">
            <div class="sb-card sb-card-body">
                <h1 class="h2 mb-1"><i class="bi bi-shield-lock text-brand" aria-hidden="true"></i> <fmt:message key="adminLogin.heading"/></h1>
                <p class="text-muted"><fmt:message key="adminLogin.sub"/></p>
                <c:if test="${not empty loginError}">
                    <div class="alert alert-danger" role="alert"><i class="bi bi-exclamation-octagon" aria-hidden="true"></i>
                        <div><fmt:message key="${loginError.messageKey}"><c:forEach items="${loginError.args}" var="a"><fmt:param value="${sb:arg(a)}"/></c:forEach></fmt:message></div>
                    </div>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/admin-login" novalidate>
                    <t:csrf/>
                    <input type="hidden" name="next" value="<c:out value='${next}'/>">
                    <t:field name="identifier" label="field.email" value="${identifier}" required="true" autocomplete="username"/>
                    <t:field name="password" label="field.password" type="password" required="true" autocomplete="current-password"/>
                    <button type="submit" class="btn btn-primary w-100"><fmt:message key="login.submit"/></button>
                    <p class="text-end small mt-2 mb-0"><a href="${pageContext.request.contextPath}/forgot-password"><fmt:message key="login.forgot"/></a></p>
                </form>
            </div>
        </div>
    </div>
</t:page>
