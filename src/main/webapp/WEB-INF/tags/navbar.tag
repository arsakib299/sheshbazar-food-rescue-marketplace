<%@ tag description="Role-aware top navigation" pageEncoding="UTF-8" %>
<%@ attribute name="active" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- Admins and sellers have long menus, so they collapse into the hamburger below 1200px (xl); everyone else below 992px (lg). --%>
<c:set var="bp" value="${not empty me and not me.customer ? 'xl' : 'lg'}"/>
<nav class="navbar navbar-expand-${bp} sb-navbar sticky-top" aria-label="<fmt:message key='nav.main'/>">
    <div class="container">
        <a class="sb-brand" href="${ctx}${empty me ? '/home' : me.homePath}">
            <span class="sb-logo" aria-hidden="true"><i class="bi bi-basket2-fill"></i></span>
            <span>Shesh<span class="accent">Bazar</span></span>
        </a>
        <div class="d-flex align-items-center gap-1 order-${bp}-3">
            <a class="sb-icon-btn" href="${fn:escapeXml(currentPath)}?${fn:escapeXml(langQuery)}lang=${lang == 'bn' ? 'en' : 'bn'}"
               lang="${lang == 'bn' ? 'en' : 'bn'}" title="<fmt:message key='nav.language'/>">
                <span class="fw-bold small">${lang == 'bn' ? 'EN' : 'বাং'}</span>
                <span class="visually-hidden"><fmt:message key="nav.language"/></span>
            </a>
            <c:if test="${not empty me}">
                <a class="sb-icon-btn ${active == 'notifications' ? 'active' : ''}" href="${ctx}/account/notifications"
                   title="<fmt:message key='nav.notifications'/>" <c:if test="${active == 'notifications'}">aria-current="page"</c:if>>
                    <i class="bi ${active == 'notifications' ? 'bi-bell-fill' : 'bi-bell'}" aria-hidden="true"></i>
                    <span class="visually-hidden"><fmt:message key="nav.notifications"/></span>
                    <c:if test="${unreadCount > 0}"><span class="sb-count">${unreadCount}</span></c:if>
                </a>
            </c:if>
            <c:if test="${empty me or me.customer}">
                <a class="sb-icon-btn d-none d-lg-inline-grid ${active == 'cart' ? 'active' : ''}" href="${ctx}/cart"
                   title="<fmt:message key='nav.cart'/>" <c:if test="${active == 'cart'}">aria-current="page"</c:if>>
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
        <div class="collapse navbar-collapse order-${bp}-2" id="mainNav">
            <ul class="navbar-nav ms-${bp}-4 me-auto">
                <c:choose>
                    <c:when test="${not empty me and me.seller}">
                        <t:navItem href="/seller/dashboard" label="nav.dashboard" name="dashboard" active="${active}" icon="speedometer2"/>
                        <t:navItem href="/seller/products" label="nav.products" name="products" active="${active}" icon="box-seam"/>
                        <t:navItem href="/seller/listings" label="nav.listings" name="listings" active="${active}" icon="tags"/>
                        <t:navItem href="/seller/orders" label="nav.sellerOrders" name="sorders" active="${active}" icon="bag-check"/>
                        <t:navItem href="/seller/earnings" label="nav.earnings" name="earnings" active="${active}" icon="wallet2"/>
                        <t:navItem href="/seller/shop" label="nav.shop" name="shop" active="${active}" icon="shop"/>
                    </c:when>
                    <c:when test="${not empty me and me.admin}">
                        <t:navItem href="/admin/dashboard" label="nav.dashboard" name="dashboard" active="${active}" icon="speedometer2"/>
                        <t:navItem href="/admin/sellers" label="nav.sellers" name="sellers" active="${active}" icon="patch-check"/>
                        <t:navItem href="/admin/customers" label="nav.customers" name="customers" active="${active}" icon="people"/>
                        <t:navItem href="/admin/listings" label="nav.moderation" name="moderation" active="${active}" icon="flag"/>
                        <t:navItem href="/admin/orders" label="nav.orders" name="aorders" active="${active}" icon="receipt"/>
                        <t:navItem href="/admin/revenue" label="nav.revenue" name="revenue" active="${active}" icon="graph-up-arrow"/>
                        <t:navItem href="/admin/audit" label="nav.audit" name="audit" active="${active}" icon="journal-text"/>
                        <t:navItem href="/admin/clock" label="nav.clock" name="clock" active="${active}" icon="clock-history"/>
                    </c:when>
                    <c:otherwise>
                        <t:navItem href="/home" label="nav.home" name="home" active="${active}" itemClass="d-none d-lg-block"/>
                        <t:navItem href="/deals" label="nav.deals" name="deals" active="${active}" itemClass="d-none d-lg-block"/>
                        <c:if test="${not empty me}">
                            <t:navItem href="/customer/orders" label="nav.orders" name="orders" active="${active}" itemClass="d-none d-lg-block"/>
                            <t:navItem href="/customer/account" label="nav.account" name="account" active="${active}" itemClass="d-none d-lg-block"/>
                        </c:if>
                    </c:otherwise>
                </c:choose>
            </ul>
            <c:if test="${not empty me}">
                <form method="post" action="${ctx}/logout" class="d-flex align-items-center gap-2 my-2 my-${bp}-0 ms-${bp}-2">
                    <t:csrf/>
                    <span class="small text-muted d-none ${me.admin ? 'd-xxl-inline' : 'd-xl-inline'} text-nowrap"><fmt:message key="nav.hello"><fmt:param value="${fn:escapeXml(me.name)}"/></fmt:message></span>
                    <button type="submit" class="btn btn-sm btn-outline-primary text-nowrap"><i class="bi bi-box-arrow-right" aria-hidden="true"></i><fmt:message key="nav.logout"/></button>
                </form>
            </c:if>
        </div>
    </div>
</nav>
