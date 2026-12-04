<t:page title="forgot.title">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="row justify-content-center py-3 py-md-5">
        <div class="col-12 mw-narrow">
            <div class="sb-card sb-card-body">
                <h1 class="h2 mb-1"><i class="bi bi-key text-brand" aria-hidden="true"></i> <fmt:message key="forgot.heading"/></h1>
                <c:choose>
                    <c:when test="${not available}">
                        <div class="alert alert-warning" role="status"><i class="bi bi-envelope-x" aria-hidden="true"></i>
                            <div><fmt:message key="forgot.unavailable"/></div></div>
                    </c:when>
                    <c:when test="${step2}">
                        <c:if test="${justSent}">
                            <div class="alert alert-info" role="status"><i class="bi bi-envelope" aria-hidden="true"></i>
                                <div><fmt:message key="forgot.sent"><fmt:param><strong><c:out value="${sentTo}"/></strong></fmt:param><fmt:param value="${minutes}"/></fmt:message></div></div>
                        </c:if>
                        <form method="post" action="${ctx}/forgot-password" novalidate>
                            <t:csrf/>
                            <input type="hidden" name="action" value="reset">
                            <t:field name="code" label="forgot.code" required="true" maxlength="6" inputmode="numeric" autocomplete="one-time-code" cssClass="code-field"/>
                            <t:field name="newPassword" label="field.newPassword" type="password" required="true" autocomplete="new-password" hint="field.passwordHint"/>
                            <t:field name="confirmPassword" label="field.confirmPassword" type="password" required="true" autocomplete="new-password"/>
                            <button type="submit" class="btn btn-primary w-100"><fmt:message key="forgot.save"/></button>
                        </form>
                        <form method="post" action="${ctx}/forgot-password" class="mt-2">
                            <t:csrf/>
                            <input type="hidden" name="action" value="send">
                            <input type="hidden" name="identifier" value="<c:out value='${sentTo}'/>">
                            <button type="submit" class="btn btn-link w-100"><fmt:message key="otp.resend"/></button>
                        </form>
                        <a class="btn btn-link w-100" href="${ctx}/forgot-password?step=again"><fmt:message key="forgot.other"/></a>
                    </c:when>
                    <c:otherwise>
                        <p class="text-muted"><fmt:message key="forgot.sub"/></p>
                        <form method="post" action="${ctx}/forgot-password" novalidate>
                            <t:csrf/>
                            <input type="hidden" name="action" value="send">
                            <t:field name="identifier" label="login.identifier" required="true" autocomplete="username" hint="login.identifierHint"/>
                            <button type="submit" class="btn btn-primary w-100"><i class="bi bi-send" aria-hidden="true"></i><fmt:message key="forgot.send"/></button>
                        </form>
                    </c:otherwise>
                </c:choose>
                <a class="btn btn-link w-100 mt-2" href="${ctx}/login"><fmt:message key="forgot.backToLogin"/></a>
            </div>
        </div>
    </div>
</t:page>
