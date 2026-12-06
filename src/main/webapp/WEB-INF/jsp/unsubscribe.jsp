<t:page title="unsubscribe.title">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <c:set var="k" value="${weekly ? 'unsubscribe.weekly.' : 'unsubscribe.'}"/>
    <div class="row justify-content-center py-3 py-md-5">
        <div class="col-12 mw-narrow">
            <div class="sb-card sb-card-body">
                <h1 class="h3 mb-2"><i class="bi bi-envelope-slash text-brand" aria-hidden="true"></i> <fmt:message key="${k}heading"/></h1>
                <c:choose>
                    <c:when test="${invalid}">
                        <p class="mb-0"><fmt:message key="${k}invalid"/></p>
                    </c:when>
                    <c:when test="${done}">
                        <div class="alert alert-success mb-2" role="status"><i class="bi bi-check2-circle" aria-hidden="true"></i>
                            <div><fmt:message key="${k}done"/></div></div>
                        <p class="small text-muted mb-0"><fmt:message key="${k}undo"/></p>
                    </c:when>
                    <c:otherwise>
                        <p><fmt:message key="${k}sub"/></p>
                        <form method="post" action="${ctx}/unsubscribe">
                            <t:csrf/>
                            <input type="hidden" name="t" value="<c:out value='${token}'/>">
                            <button type="submit" class="btn btn-primary w-100"><fmt:message key="${k}confirm"/></button>
                        </form>
                    </c:otherwise>
                </c:choose>
                <a class="btn btn-link w-100 mt-2" href="${ctx}/home"><fmt:message key="nav.home"/></a>
            </div>
        </div>
    </div>
</t:page>
