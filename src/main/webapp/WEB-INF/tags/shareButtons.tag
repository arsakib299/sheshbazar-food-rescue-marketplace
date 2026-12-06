<%@ tag description="Share a deal or shop: phone share sheet (where available), WhatsApp, Facebook and copy link" pageEncoding="UTF-8" %>
<%@ attribute name="link" required="true" description="absolute link to share" %>
<%@ attribute name="text" required="true" description="message that goes with the link" %>
<%@ attribute name="id" required="true" description="unique id for the copy field" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<div class="share-row d-flex flex-wrap gap-2 align-items-center mb-3">
    <span class="small text-muted"><i class="bi bi-share" aria-hidden="true"></i> <fmt:message key="share.label"/></span>
    <button type="button" class="btn btn-sm btn-soft" hidden data-share="<c:out value='${link}'/>" data-share-text="<c:out value='${text}'/>">
        <i class="bi bi-box-arrow-up" aria-hidden="true"></i> <fmt:message key="share.native"/></button>
    <a class="btn btn-sm btn-soft" target="_blank" rel="noopener"
       href="https://wa.me/?text=${fn:escapeXml(sb:urlEncode(text.concat(' ').concat(link)))}"><i class="bi bi-whatsapp" aria-hidden="true"></i> WhatsApp</a>
    <a class="btn btn-sm btn-soft" target="_blank" rel="noopener"
       href="https://www.facebook.com/sharer/sharer.php?u=${fn:escapeXml(sb:urlEncode(link))}"><i class="bi bi-facebook" aria-hidden="true"></i> Facebook</a>
    <input class="visually-hidden" id="${id}" type="text" value="<c:out value='${link}'/>" readonly tabindex="-1" aria-hidden="true">
    <button type="button" class="btn btn-sm btn-soft" data-copy="${id}" data-t-copied="<fmt:message key='share.copied'/>">
        <i class="bi bi-link-45deg" aria-hidden="true"></i> <fmt:message key="share.copy"/></button>
    <span class="small text-muted" role="status" aria-live="polite" data-copy-status="${id}"></span>
</div>
