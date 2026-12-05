<%@ tag description="Invite a friend: personal link with copy and share buttons, and what the invites achieved" pageEncoding="UTF-8" %>
<%@ attribute name="invite" required="true" type="com.sheshbazar.service.ReferralService.InviteSummary" %>
<%@ attribute name="link" required="true" description="absolute invite link" %>
<%@ attribute name="seller" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<c:set var="shareText"><fmt:message key="${seller ? 'invite.shareSeller' : 'invite.shareCustomer'}"/></c:set>
<section class="sb-card sb-card-body mt-4" id="invite" aria-labelledby="invite-h">
    <h2 class="h5" id="invite-h"><i class="bi bi-gift text-accent" aria-hidden="true"></i>
        <fmt:message key="${seller ? 'invite.sellerHeading' : 'invite.heading'}"/></h2>
    <p class="mb-2"><fmt:message key="${seller ? 'invite.sellerText' : 'invite.text'}"/></p>
    <label class="form-label small fw-semibold" for="invite-link"><fmt:message key="invite.yourLink"/></label>
    <div class="input-group mb-2">
        <input class="form-control" id="invite-link" type="text" value="<c:out value='${link}'/>" readonly>
        <button class="btn btn-outline-primary" type="button" data-copy="invite-link"
                data-t-copied="<fmt:message key='invite.copied'/>"><i class="bi bi-clipboard" aria-hidden="true"></i> <fmt:message key="invite.copy"/></button>
    </div>
    <p class="small text-muted mb-2" role="status" aria-live="polite" data-copy-status="invite-link"></p>
    <div class="d-flex flex-wrap gap-2 mb-3">
        <a class="btn btn-sm btn-soft" target="_blank" rel="noopener"
           href="https://wa.me/?text=${fn:escapeXml(sb:urlEncode(shareText.concat(' ').concat(link)))}"><i class="bi bi-whatsapp" aria-hidden="true"></i> WhatsApp</a>
        <a class="btn btn-sm btn-soft" target="_blank" rel="noopener"
           href="https://www.facebook.com/sharer/sharer.php?u=${fn:escapeXml(sb:urlEncode(link))}"><i class="bi bi-facebook" aria-hidden="true"></i> Facebook</a>
    </div>
    <div class="row g-2">
        <div class="col-6"><div class="stat-tile"><div class="stat-label"><fmt:message key="invite.joined"/></div><div class="stat-value">${invite.invited}</div></div></div>
        <div class="col-6"><div class="stat-tile"><div class="stat-label"><fmt:message key="${seller ? 'invite.activeShops' : 'invite.activeFriends'}"/></div><div class="stat-value">${invite.active}</div></div></div>
    </div>
    <c:if test="${seller}">
        <c:choose>
            <c:when test="${empty invite.freeMonths}"><p class="small text-muted mt-2 mb-0"><fmt:message key="invite.noFreeMonths"/></p></c:when>
            <c:otherwise>
                <p class="mt-2 mb-0"><i class="bi bi-stars text-accent" aria-hidden="true"></i> <fmt:message key="invite.freeMonths"/>
                    <c:forEach items="${invite.freeMonths}" var="m" varStatus="s"><span class="sb-badge tone-success">${sb:month(m, lang)}</span><c:if test="${not s.last}"> </c:if></c:forEach></p>
            </c:otherwise>
        </c:choose>
    </c:if>
    <p class="small text-muted mt-2 mb-0"><fmt:message key="${seller ? 'invite.sellerRules' : 'invite.rules'}"/></p>
</section>
