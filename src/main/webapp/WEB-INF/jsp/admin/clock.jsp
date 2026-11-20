<t:page title="clock.title" active="clock">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head"><h1><i class="bi bi-clock-history text-accent" aria-hidden="true"></i> <fmt:message key="clock.heading"/></h1></div>
    <p class="text-muted"><fmt:message key="clock.sub"/></p>
    <div class="row g-4">
        <div class="col-lg-7">
            <section class="sb-card sb-card-body next-panel" aria-labelledby="now-h">
                <h2 class="h4" id="now-h"><fmt:message key="clock.appTime"/></h2>
                <p class="display-6 fw-bold text-brand mb-1">${sb:fullDateTime(clock.appNow)}</p>
                <p class="small text-muted">
                    <c:choose>
                        <c:when test="${clock.shifted}"><fmt:message key="clock.offset"><fmt:param value="${clock.offsetHours}"/><fmt:param value="${clock.offsetMinutes}"/></fmt:message></c:when>
                        <c:otherwise><fmt:message key="clock.real"/></c:otherwise>
                    </c:choose>
                </p>
                <form method="post" action="${ctx}/admin/clock" class="d-flex gap-2 flex-wrap">
                    <t:csrf/>
                    <input type="hidden" name="action" value="advance">
                    <button class="btn btn-accent" name="hours" value="1">+1 <fmt:message key="clock.hour"/></button>
                    <button class="btn btn-accent" name="hours" value="6">+6 <fmt:message key="clock.hours"/></button>
                    <button class="btn btn-accent" name="hours" value="24">+24 <fmt:message key="clock.hours"/></button>
                </form>
                <c:if test="${clock.shifted}">
                    <form method="post" action="${ctx}/admin/clock" class="mt-3" data-confirm="<fmt:message key='clock.resetConfirm'/>">
                        <t:csrf/>
                        <input type="hidden" name="action" value="reset">
                        <button class="btn btn-outline-primary" type="submit"><i class="bi bi-arrow-counterclockwise" aria-hidden="true"></i><fmt:message key="clock.reset"/></button>
                    </form>
                </c:if>
                <h3 class="h6 mt-4"><fmt:message key="clock.whatHappens"/></h3>
                <ul class="small mb-0">
                    <li><fmt:message key="clock.effect1"/></li>
                    <li><fmt:message key="clock.effect2"/></li>
                    <li><fmt:message key="clock.effect3"/></li>
                    <li><fmt:message key="clock.effect4"/></li>
                </ul>
            </section>
        </div>
        <div class="col-lg-5">
            <section class="sb-card sb-card-body" aria-labelledby="buf-h">
                <h2 class="h5" id="buf-h"><fmt:message key="clock.buffer"/></h2>
                <p class="small text-muted"><fmt:message key="clock.bufferText"/></p>
                <form method="post" action="${ctx}/admin/clock" class="d-flex gap-2 align-items-end">
                    <t:csrf/>
                    <input type="hidden" name="action" value="buffer">
                    <div>
                        <label class="form-label" for="buffer"><fmt:message key="clock.minutes"/></label>
                        <input class="form-control input-mid" id="buffer" name="buffer" type="number" min="0" max="360" value="${clock.bufferMinutes}" inputmode="numeric">
                    </div>
                    <button class="btn btn-outline-primary" type="submit"><fmt:message key="common.save"/></button>
                </form>
            </section>
            <div class="alert alert-info mt-4"><i class="bi bi-info-circle" aria-hidden="true"></i><div><fmt:message key="clock.resetNote"/></div></div>
        </div>
    </div>
</t:page>
