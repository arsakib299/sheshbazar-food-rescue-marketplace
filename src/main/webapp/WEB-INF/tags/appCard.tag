<%@ tag description="SheshBazar on your phone: install the app and turn on notifications for this device (app.js)" pageEncoding="UTF-8" %>
<%@ attribute name="seller" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pushKey" value="${applicationScope.pushPublicKey}"/>
<%-- Hidden until app.js finds the browser can install or push; without JavaScript nothing is shown. --%>
<section class="sb-card sb-card-body mt-4" id="phone-app" aria-labelledby="app-h" data-app-card hidden
         data-push-key="<c:out value='${pushKey}'/>" data-push-url="${ctx}/account/push"
         data-csrf="<c:out value='${sessionScope.csrfToken}'/>"
         data-t-on="<fmt:message key='app.pushOn'/>" data-t-off="<fmt:message key='app.pushOff'/>"
         data-t-denied="<fmt:message key='app.pushDenied'/>" data-t-failed="<fmt:message key='app.pushFailed'/>">
    <h2 class="h5" id="app-h"><i class="bi bi-phone text-brand" aria-hidden="true"></i> <fmt:message key="app.heading"/></h2>
    <p class="mb-2"><fmt:message key="${seller ? 'app.textSeller' : 'app.text'}"/></p>
    <div class="d-flex flex-wrap gap-2 align-items-center">
        <button type="button" class="btn btn-primary btn-sm" data-push-enable hidden><i class="bi bi-bell" aria-hidden="true"></i> <fmt:message key="app.pushEnable"/></button>
        <button type="button" class="btn btn-outline-primary btn-sm" data-push-disable hidden><i class="bi bi-bell-slash" aria-hidden="true"></i> <fmt:message key="app.pushDisable"/></button>
        <button type="button" class="btn btn-soft btn-sm" data-install hidden><i class="bi bi-download" aria-hidden="true"></i> <fmt:message key="app.install"/></button>
    </div>
    <p class="small mt-2 mb-0" role="status" aria-live="polite" data-push-status></p>
    <p class="small text-muted mt-2 mb-0" data-ios-hint hidden><i class="bi bi-apple" aria-hidden="true"></i> <fmt:message key="app.iosHint"/></p>
</section>
