<%@ tag description="Shared page layout: head, navbar, flash, footer, bottom nav" pageEncoding="UTF-8" %>
<%@ attribute name="title" required="true" description="i18n key for the page title" %>
<%@ attribute name="active" required="false" description="Active navigation item" %>
<%@ attribute name="map" required="false" type="java.lang.Boolean" description="Load the interactive map (Leaflet)" %>
<%@ attribute name="mapScript" required="false" description="Map script under /assets/js (default location-map)" %>
<%@ attribute name="shareTitle" required="false" description="plain-text title for link previews (default: the page title)" %>
<%@ attribute name="shareImage" required="false" description="path of the link preview picture (default: /assets/img/og-image.png)" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="customerNav" value="${empty me or me.customer}"/>
<!doctype html>
<html lang="${lang}" class="${lowData ? 'low-data' : ''}">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <c:choose>
        <c:when test="${not empty requestScope.metaDescription}"><meta name="description" content="<c:out value='${requestScope.metaDescription}'/>"></c:when>
        <c:otherwise><meta name="description" content="<fmt:message key='app.tagline'/>"></c:otherwise>
    </c:choose>
    <meta name="theme-color" content="#1b6f41">
    <title><fmt:message key="${title}"/> · SheshBazar</title>
    <%-- Link previews (Facebook, Messenger, WhatsApp, X): absolute URLs; RemoteIpValve makes the scheme https. --%>
    <c:set var="siteBase" value="${pageContext.request.scheme}://${header.host}${ctx}"/>
    <fmt:message key="${title}" var="pageTitle"/>
    <meta property="og:type" content="website">
    <meta property="og:site_name" content="SheshBazar">
    <meta property="og:title" content="<c:out value='${empty shareTitle ? pageTitle : shareTitle}'/> · SheshBazar">
    <meta property="og:description" content="<fmt:message key='app.shareDescription'/>">
    <meta property="og:image" content="<c:out value='${siteBase}${empty shareImage ? "/assets/img/og-image.png" : shareImage}'/>">
    <c:if test="${empty shareImage}">
        <meta property="og:image:width" content="1200">
        <meta property="og:image:height" content="630">
    </c:if>
    <c:set var="shareQuery" value='${requestScope["jakarta.servlet.forward.query_string"]}'/>
    <meta property="og:url" content="<c:out value='${siteBase}${requestScope["jakarta.servlet.forward.servlet_path"]}${empty shareQuery ? "" : "?"}${shareQuery}'/>">
    <meta name="twitter:card" content="summary_large_image">
    <c:if test="${not empty requestScope.canonical}"><link rel="canonical" href="<c:out value='${requestScope.canonical}'/>"></c:if>
    <%-- schema.org data for search engines; built and JSON-escaped in StructuredData ("<" written as <). --%>
    <c:if test="${not empty requestScope.jsonLd}"><script type="application/ld+json">${requestScope.jsonLd}</script></c:if>
    <link rel="icon" href="${ctx}/assets/img/favicon.svg" type="image/svg+xml">
    <link rel="manifest" href="${ctx}/manifest.webmanifest">
    <link rel="apple-touch-icon" href="${ctx}/assets/img/apple-touch-icon.png">
    <meta name="apple-mobile-web-app-capable" content="yes">
    <meta name="mobile-web-app-capable" content="yes">
    <meta name="apple-mobile-web-app-title" content="SheshBazar">
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Hind+Siliguri:wght@400;500;600;700&family=Inter:wght@400;500;600;700;800&display=swap">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          integrity="sha384-QWTKZyjpPEjISv5WaRU9OFeRpok6YctnYmDr5pNlyT2bRjXh0JMhjY6hW+ALEwIH" crossorigin="anonymous">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <c:if test="${map}">
        <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css"
              integrity="sha384-sHL9NAb7lN7rfvG5lfHpm643Xkcjzp4jFvuavGOndn6pjVqS6ny56CAt3nsEVT4H" crossorigin="anonymous">
    </c:if>
    <link rel="stylesheet" href="${ctx}/assets/css/sheshbazar.css?v=${assetVersion}">
</head>
<body class="${customerNav ? 'has-bottom-nav' : ''}" data-server-now="${nowMillis}"
      data-t-d="<fmt:message key='time.d'/>" data-t-h="<fmt:message key='time.h'/>"
      data-t-m="<fmt:message key='time.m'/>" data-t-s="<fmt:message key='time.s'/>"
      data-t-ended="<fmt:message key='countdown.ended'/>" data-t-locating="<fmt:message key='gps.locating'/>"
      data-t-located="<fmt:message key='gps.located'/>" data-t-gps="<fmt:message key='gps.denied'/>"
      data-t-choose="<fmt:message key='common.choose'/>" data-t-time="<fmt:message key='common.time'/>">
<a class="skip-link" href="#main"><fmt:message key="a11y.skip"/></a>
<c:if test="${clockShifted}">
    <div class="sb-demo-banner" role="status"><i class="bi bi-clock-history" aria-hidden="true"></i>
        <fmt:message key="demo.banner"/></div>
</c:if>
<t:navbar active="${active}"/>
<main id="main" tabindex="-1">
    <div class="container py-3">
        <t:flash/>
        <jsp:doBody/>
    </div>
</main>
<footer class="sb-footer mt-5">
    <div class="container py-4 d-flex flex-column flex-md-row justify-content-between gap-2">
        <div><strong class="text-brand">SheshBazar</strong> · <fmt:message key="app.tagline"/></div>
        <div class="d-flex gap-3 align-items-center flex-wrap">
            <button type="button" class="btn btn-sm btn-link p-0" data-toggle-lowdata aria-pressed="${lowData}">
                <i class="bi bi-reception-2" aria-hidden="true"></i>
                <fmt:message key="${lowData ? 'lowdata.off' : 'lowdata.on'}"/>
            </button>
            <a href="${ctx}/for-shops"><fmt:message key="footer.forShops"/></a>
            <a href="${ctx}/help"><fmt:message key="footer.help"/></a>
            <a href="${ctx}/terms"><fmt:message key="footer.terms"/></a>
            <a href="${ctx}/privacy"><fmt:message key="footer.privacy"/></a>
            <span><fmt:message key="footer.timezone"/></span>
        </div>
    </div>
</footer>
<c:if test="${customerNav}">
    <nav class="sb-bottom-nav" aria-label="<fmt:message key='nav.mobile'/>">
        <a href="${ctx}/home" class="${active == 'home' ? 'active' : ''}" ${active == 'home' ? 'aria-current="page"' : ''}><i class="bi bi-house" aria-hidden="true"></i><fmt:message key="nav.home"/></a>
        <a href="${ctx}/deals" class="${active == 'deals' ? 'active' : ''}" ${active == 'deals' ? 'aria-current="page"' : ''}><i class="bi bi-search" aria-hidden="true"></i><fmt:message key="nav.deals"/></a>
        <a href="${ctx}/cart" class="${active == 'cart' ? 'active' : ''}" ${active == 'cart' ? 'aria-current="page"' : ''}><i class="bi bi-bag" aria-hidden="true"></i><fmt:message key="nav.cart"/>
            <c:if test="${cartCount > 0}"><span class="sb-count">${cartCount}</span></c:if></a>
        <a href="${ctx}/customer/orders" class="${active == 'orders' ? 'active' : ''}" ${active == 'orders' ? 'aria-current="page"' : ''}><i class="bi bi-receipt" aria-hidden="true"></i><fmt:message key="nav.orders"/></a>
        <c:choose>
            <c:when test="${empty me}">
                <a href="${ctx}/login"><i class="bi bi-box-arrow-in-right" aria-hidden="true"></i><fmt:message key="nav.login"/></a>
            </c:when>
            <c:otherwise>
                <a href="${ctx}/customer/account" class="${active == 'account' ? 'active' : ''}" ${active == 'account' ? 'aria-current="page"' : ''}><i class="bi bi-person" aria-hidden="true"></i><fmt:message key="nav.account"/></a>
            </c:otherwise>
        </c:choose>
    </nav>
</c:if>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"
        integrity="sha384-YvpcrYf0tY3lHB60NNkmXc5s9fDVZLESaAA55NDzOxhy9GkcIdslK1eN7N6jIeHz" crossorigin="anonymous"></script>
<script src="${ctx}/assets/js/app.js?v=${assetVersion}"></script>
<c:if test="${map}">
    <script src="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js"
            integrity="sha384-cxOPjt7s7Iz04uaHJceBmS+qpjv2JkIHNVcuOrM+YHwZOmJGBXI00mdUXEq65HTH" crossorigin="anonymous"></script>
    <%-- Tile provider settings (configurable: MAP_TILE_URL etc.), read by map-tiles.js. --%>
    <div id="sb-map-tiles" hidden data-url="<c:out value='${applicationScope.mapTileUrl}'/>"
         data-subdomains="<c:out value='${applicationScope.mapTileSubdomains}'/>"
         data-attribution="<c:out value='${applicationScope.mapTileAttribution}'/>"
         data-max-zoom="${applicationScope.mapTileMaxZoom}"></div>
    <script src="${ctx}/assets/js/map-tiles.js?v=${assetVersion}"></script>
    <script src="${ctx}/assets/js/${empty mapScript ? 'location-map' : mapScript}.js?v=${assetVersion}"></script>
</c:if>
</body>
</html>
