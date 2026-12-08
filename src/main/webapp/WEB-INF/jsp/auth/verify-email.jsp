<t:page title="otp.title">
    <div class="row justify-content-center py-3 py-md-5">
        <div class="col-12 mw-narrow">
            <div class="sb-card sb-card-body">
                <h1 class="h2 mb-1"><i class="bi bi-envelope-check text-brand" aria-hidden="true"></i> <fmt:message key="otp.heading"/></h1>
                <p class="text-muted"><fmt:message key="otp.sub"><fmt:param><strong><c:out value="${email}"/></strong></fmt:param></fmt:message></p>
                <c:if test="${not empty devCode}">
                    <div class="alert alert-warning" role="status"><i class="bi bi-tools" aria-hidden="true"></i>
                        <div><fmt:message key="otp.devNotice"/> <strong class="fs-5 font-monospace">${devCode}</strong></div>
                    </div>
                </c:if>
                <c:if test="${sent and empty devCode and channel == 'EMAIL'}">
                    <div class="alert alert-success" role="status"><i class="bi bi-envelope" aria-hidden="true"></i>
                        <div><fmt:message key="otp.emailNotice"><fmt:param><c:out value="${email}"/></fmt:param></fmt:message></div>
                    </div>
                </c:if>
                <c:if test="${channel == 'THROTTLED'}">
                    <div class="alert alert-warning" role="status"><i class="bi bi-hourglass-split" aria-hidden="true"></i>
                        <div><fmt:message key="otp.throttled"/></div>
                    </div>
                </c:if>
                <c:if test="${sent and empty devCode and channel != 'EMAIL' and channel != 'THROTTLED'}">
                    <div class="alert alert-info" role="status"><i class="bi bi-bell" aria-hidden="true"></i>
                        <div><fmt:message key="${channel == 'IN_APP' ? 'otp.inAppNotice' : 'otp.checkNotice'}"/>
                            <a href="${pageContext.request.contextPath}/account/notifications" target="_blank" rel="noopener"><fmt:message key="otp.openNotifications"/></a></div>
                    </div>
                </c:if>
                <c:choose>
                    <c:when test="${sent}">
                        <form method="post" action="${pageContext.request.contextPath}/verify-email" novalidate>
                            <t:csrf/>
                            <label class="form-label" for="f-code"><fmt:message key="otp.code"/></label>
                            <input class="form-control code-input mb-2 ${codeError ? 'is-invalid' : ''}" id="f-code" name="code"
                                   inputmode="numeric" autocomplete="one-time-code" maxlength="6" pattern="[0-9]{6}" required
                                   <c:if test="${codeError}">aria-invalid="true" aria-describedby="e-code"</c:if>>
                            <c:if test="${codeError}"><div class="invalid-feedback d-block mb-2" id="e-code"><fmt:message key="otp.wrong"/></div></c:if>
                            <button type="submit" class="btn btn-primary w-100"><fmt:message key="otp.verify"/></button>
                        </form>
                        <form method="post" action="${pageContext.request.contextPath}/verify-email" class="mt-2">
                            <t:csrf/>
                            <button type="submit" name="action" value="send" class="btn btn-link w-100"><fmt:message key="otp.resend"/></button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${pageContext.request.contextPath}/verify-email">
                            <t:csrf/>
                            <button type="submit" name="action" value="send" class="btn btn-primary w-100"><i class="bi bi-send" aria-hidden="true"></i><fmt:message key="otp.send"/></button>
                        </form>
                    </c:otherwise>
                </c:choose>
                <a class="btn btn-link w-100 mt-2" href="${pageContext.request.contextPath}${me.homePath}"><fmt:message key="otp.later"/></a>
            </div>
        </div>
    </div>
</t:page>
