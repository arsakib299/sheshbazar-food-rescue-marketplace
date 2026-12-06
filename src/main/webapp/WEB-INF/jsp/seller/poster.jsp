<t:page title="poster.title" active="dashboard">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="no-print">
        <div class="page-head flex-wrap gap-2">
            <div>
                <h1 class="mb-1"><fmt:message key="poster.heading"/></h1>
                <p class="text-muted mb-0"><fmt:message key="poster.sub"/></p>
            </div>
            <div class="d-flex gap-2">
                <button type="button" class="btn btn-primary" data-print><i class="bi bi-printer" aria-hidden="true"></i> <fmt:message key="poster.print"/></button>
                <a class="btn btn-outline-secondary" href="${ctx}/seller/dashboard"><fmt:message key="common.back"/></a>
            </div>
        </div>
        <c:if test="${not shop.verified}">
            <div class="alert alert-warning d-flex gap-2" role="status"><i class="bi bi-exclamation-triangle" aria-hidden="true"></i>
                <span><fmt:message key="poster.notVerified"/></span></div>
        </c:if>
        <p class="small text-muted"><i class="bi bi-lightbulb" aria-hidden="true"></i> <fmt:message key="poster.tip"/></p>
    </div>

    <article class="poster" aria-label="<fmt:message key='poster.heading'/>">
        <header class="poster-brand">
            <img src="${ctx}/assets/img/favicon.svg" alt="" width="40" height="40">
            <span>SheshBazar <span class="poster-brand-bn">শেষবাজার</span></span>
        </header>
        <p class="poster-kicker">বাড়তি খাবার, কম দামে<span>Good food at lower prices, before it goes to waste</span></p>
        <h2 class="poster-shop"><c:out value="${shop.name}"/></h2>
        <p class="poster-lead">আজকের ডিল দেখতে স্ক্যান করুন<span>Scan to see today's deals</span></p>
        <svg class="poster-qr" viewBox="0 0 ${qr.size} ${qr.size}" role="img" shape-rendering="crispEdges"
             aria-label="<fmt:message key='poster.qrLabel'><fmt:param value='${shop.name}'/></fmt:message>">
            <rect width="${qr.size}" height="${qr.size}" fill="#ffffff"/>
            <path d="${qr.path}" fill="#111827"/>
        </svg>
        <p class="poster-url"><c:out value="${shopLinkShort}"/></p>
        <ol class="poster-steps">
            <li><span class="poster-step-no">১</span><strong>স্ক্যান করুন</strong><span>Scan the code</span></li>
            <li><span class="poster-step-no">২</span><strong>অনলাইনে রিজার্ভ করুন</strong><span>Reserve online</span></li>
            <li><span class="poster-step-no">৩</span><strong>দোকানে এসে নিন, এখানে টাকা দিন</strong><span>Collect &amp; pay at the counter</span></li>
        </ol>
        <p class="poster-foot">একসাথে খাবার নষ্ট কমাই · Less food waste, together</p>
    </article>
</t:page>
