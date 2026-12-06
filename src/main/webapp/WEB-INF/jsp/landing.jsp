<t:page title="landing.title">
    <section class="py-3 py-md-5">
        <div class="row justify-content-center">
            <div class="col-lg-9">
                <div class="text-center mb-4 mb-md-5">
                    <p class="sb-badge tone-accent mb-3"><i class="bi bi-leaf" aria-hidden="true"></i><fmt:message key="app.tagline"/></p>
                    <h1 class="display-6 fw-bold"><fmt:message key="landing.heading"/></h1>
                    <p class="text-muted fs-5 mb-0"><fmt:message key="landing.sub"/></p>
                </div>
                <div class="row g-3 g-md-4">
                    <div class="col-md-6">
                        <a class="role-card customer" href="${pageContext.request.contextPath}/home">
                            <div class="role-icon"><i class="bi bi-bag-heart" aria-hidden="true"></i></div>
                            <h2 class="h3"><fmt:message key="landing.customer"/></h2>
                            <p class="text-muted mb-3"><fmt:message key="landing.customerText"/></p>
                            <span class="btn btn-primary"><fmt:message key="landing.customerCta"/> <i class="bi bi-arrow-right" aria-hidden="true"></i></span>
                        </a>
                    </div>
                    <div class="col-md-6">
                        <a class="role-card seller" href="${pageContext.request.contextPath}/login?as=SELLER">
                            <div class="role-icon"><i class="bi bi-shop" aria-hidden="true"></i></div>
                            <h2 class="h3"><fmt:message key="landing.seller"/></h2>
                            <p class="text-muted mb-3"><fmt:message key="landing.sellerText"/></p>
                            <span class="btn btn-accent"><fmt:message key="landing.sellerCta"/> <i class="bi bi-arrow-right" aria-hidden="true"></i></span>
                        </a>
                    </div>
                </div>
                <p class="text-center mt-3 mb-0"><a href="${pageContext.request.contextPath}/for-shops"><i class="bi bi-shop" aria-hidden="true"></i> <fmt:message key="landing.forShops"/></a></p>
                <t:impact impact="${impact}"/>
                <ul class="list-unstyled d-flex flex-wrap justify-content-center gap-4 mt-5 text-muted small">
                    <li><i class="bi bi-clock text-brand" aria-hidden="true"></i> <fmt:message key="landing.point1"/></li>
                    <li><i class="bi bi-geo-alt text-brand" aria-hidden="true"></i> <fmt:message key="landing.point2"/></li>
                    <li><i class="bi bi-shield-check text-brand" aria-hidden="true"></i> <fmt:message key="landing.point3"/></li>
                </ul>
            </div>
        </div>
    </section>
</t:page>
