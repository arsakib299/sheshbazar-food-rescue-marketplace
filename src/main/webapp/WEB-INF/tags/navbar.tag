<%@ tag description="Role-aware top navigation" pageEncoding="UTF-8" %>
<%@ attribute name="active" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<nav class="navbar navbar-expand-lg sb-navbar sticky-top" aria-label="<fmt:message key='nav.main'/>">
    <div class="container">
        <a class="sb-brand" href="${ctx}${empty me ? '/home' : me.homePath}">
            <span class="sb-logo" aria-hidden="true"><i class="bi bi-basket2-fill"></i></span>
            <span>Shesh<span class="accent">Bazar</span></span>
        </a>
        <div class="d-flex align-items-center gap-1 order-lg-3">
            <a class="sb-icon-btn" href="${fn:escapeXml(currentPath)}?${fn:escapeXml(langQuery)}lang=${lang == 'bn' ? 'en' : 'bn'}"
               lang="${lang == 'bn' ? 'en' : 'bn'}" title="<fmt:message key='nav.language'/>">
                <span class="fw-bold small">${lang == 'bn' ? 'EN' : 'বাং'}</span>
                <span class="visually-hidden"><fmt:message key="nav.language"/></span>
            </a>
            <c:if test="${not empty me}">
                <a class="sb-icon-btn" href="${ctx}/account/notifications" title="<fmt:message key='nav.notifications'/>">
                    <i class="bi bi-bell" aria-hidden="true"></i>
                    <span class="visually-hidden"><fmt:message key="nav.notifications"/></span>
                    <c:if test="${unreadCount > 0}"><span class="sb-count">${unreadCount}</span></c:if>
                </a>
            </c:if>
            <c:if test="${empty me or me.customer}">
                <a class="sb-icon-btn d-none d-lg-inline-grid" href="${ctx}/cart" title="<fmt:message key='nav.cart'/>">
                    <i class="bi bi-bag" aria-hidden="true"></i>
                    <span class="visually-hidden"><fmt:message key="nav.cart"/></span>
                    <c:if test="${cartCount > 0}"><span class="sb-count">${cartCount}</span></c:if>
                </a>
            </c:if>
            <c:if test="${not empty me and not me.customer}">
                <button class="navbar-toggler border-0" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav"
                        aria-controls="mainNav" aria-expanded="false" aria-label="<fmt:message key='nav.toggle'/>">
                    <span class="navbar-toggler-icon"></span>
                </button>
            </c:if>
            <c:if test="${empty me}">
                <a class="btn btn-sm btn-primary ms-1" href="${ctx}/login"><fmt:message key="nav.login"/></a>
            </c:if>
        </div>
        <div class="collapse navbar-collapse order-lg-2" id="mainNav">
            <ul class="navbar-nav ms-lg-4 me-auto">
                <c:choose>
                    <c:when test="${not empty me and me.seller}">
                        <li class="nav-item"><a class="nav-link ${active == 'dashboard' ? 'active' : ''}" href="${ctx}/seller/dashboard"><i class="bi bi-speedometer2" aria-hidden="true"></i><fmt:message key="nav.dashboard"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'products' ? 'active' : ''}" href="${ctx}/seller/products"><i class="bi bi-box-seam" aria-hidden="true"></i><fmt:message key="nav.products"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'listings' ? 'active' : ''}" href="${ctx}/seller/listings"><i class="bi bi-tags" aria-hidden="true"></i><fmt:message key="nav.listings"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'sorders' ? 'active' : ''}" href="${ctx}/seller/orders"><i class="bi bi-bag-check" aria-hidden="true"></i><fmt:message key="nav.sellerOrders"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'shop' ? 'active' : ''}" href="${ctx}/seller/shop"><i class="bi bi-shop" aria-hidden="true"></i><fmt:message key="nav.shop"/></a></li>
                    </c:when>
                    <c:when test="${not empty me and me.admin}">
                        <li class="nav-item"><a class="nav-link ${active == 'dashboard' ? 'active' : ''}" href="${ctx}/admin/dashboard"><i class="bi bi-speedometer2" aria-hidden="true"></i><fmt:message key="nav.dashboard"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'sellers' ? 'active' : ''}" href="${ctx}/admin/sellers"><i class="bi bi-patch-check" aria-hidden="true"></i><fmt:message key="nav.sellers"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'customers' ? 'active' : ''}" href="${ctx}/admin/customers"><i class="bi bi-people" aria-hidden="true"></i><fmt:message key="nav.customers"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'moderation' ? 'active' : ''}" href="${ctx}/admin/listings"><i class="bi bi-flag" aria-hidden="true"></i><fmt:message key="nav.moderation"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'aorders' ? 'active' : ''}" href="${ctx}/admin/orders"><i class="bi bi-receipt" aria-hidden="true"></i><fmt:message key="nav.orders"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'audit' ? 'active' : ''}" href="${ctx}/admin/audit"><i class="bi bi-journal-text" aria-hidden="true"></i><fmt:message key="nav.audit"/></a></li>
                        <li class="nav-item"><a class="nav-link ${active == 'clock' ? 'active' : ''}" href="${ctx}/admin/clock"><i class="bi bi-clock-history" aria-hidden="true"></i><fmt:message key="nav.clock"/></a></li>
                    </c:when>
                    <c:otherwise>
                        <li class="nav-item d-none d-lg-block"><a class="nav-link ${active == 'home' ? 'active' : ''}" href="${ctx}/home"><fmt:message key="nav.home"/></a></li>
                        <li class="nav-item d-none d-lg-block"><a class="nav-link ${active == 'deals' ? 'active' : ''}" href="${ctx}/deals"><fmt:message key="nav.deals"/></a></li>
                        <c:if test="${not empty me}">
                            <li class="nav-item d-none d-lg-block"><a class="nav-link ${active == 'orders' ? 'active' : ''}" href="${ctx}/customer/orders"><fmt:message key="nav.orders"/></a></li>
                            <li class="nav-item d-none d-lg-block"><a class="nav-link ${active == 'account' ? 'active' : ''}" href="${ctx}/customer/account"><fmt:message key="nav.account"/></a></li>
                        </c:if>
                    </c:otherwise>
                </c:choose>
            </ul>
            <c:if test="${not empty me}">
                <form method="post" action="${ctx}/logout" class="d-flex align-items-center gap-2 my-2 my-lg-0 ms-lg-2">
                    <t:csrf/>
                    <span class="small text-muted d-none d-xl-inline"><fmt:message key="nav.hello"><fmt:param value="${me.name}"/></fmt:message></span>
                    <button type="submit" class="btn btn-sm btn-outline-primary"><i class="bi bi-box-arrow-right" aria-hidden="true"></i><fmt:message key="nav.logout"/></button>
                </form>
            </c:if>
        </div>
    </div>
</nav>
