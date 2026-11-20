<%@ page isErrorPage="true" %>
<c:set var="code" value="${pageContext.errorData.statusCode}"/>
<c:set var="kind" value="${code == 404 ? '404' : (code == 403 ? '403' : (code == 405 ? '404' : '500'))}"/>
<t:page title="error.${kind}.title">
    <div class="row justify-content-center py-5">
        <div class="col-12 mw-form text-center">
            <div class="sb-empty">
                <i class="bi ${kind == '404' ? 'bi-signpost-split' : (kind == '403' ? 'bi-lock' : 'bi-cone-striped')}" aria-hidden="true"></i>
                <h1 class="h3 mt-2"><fmt:message key="error.${kind}.title"/></h1>
                <p><fmt:message key="error.${kind}.text"/></p>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/"><fmt:message key="error.home"/></a>
            </div>
        </div>
    </div>
</t:page>
