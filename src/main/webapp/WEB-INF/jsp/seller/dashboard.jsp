<t:page title="sellerDash.title" active="dashboard">
    <c:set var="ctx" value="${pageContext.request.contextPath}"/>
    <div class="page-head">
        <div>
            <h1><fmt:message key="sellerDash.heading"><fmt:param value="${me.name}"/></fmt:message></h1>
            <p class="text-muted mb-0"><c:out value="${seller.shop.name}"/> · <t:status value="${seller.status}" prefix="status.seller"/></p>
        </div>
        <a class="btn btn-primary" href="${ctx}/seller/products"><i class="bi bi-plus-lg" aria-hidden="true"></i><fmt:message key="sellerDash.addStock"/></a>
    </div>
    <t:verificationBanner seller="${seller}"/>
</t:page>
