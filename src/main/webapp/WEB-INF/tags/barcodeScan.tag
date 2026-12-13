<%@ tag description="Barcode box with a camera button; fills #add-product or opens the shop's own product" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sb-card sb-card-body mb-4 mw-form" id="scan" aria-labelledby="scan-h" hidden data-scan="${ctx}/seller/barcode" data-product="${ctx}/seller/product?id="
         data-zxing="${ctx}/assets/vendor/zxing-0.23.0.min.js" data-t-camera="<fmt:message key='barcode.cameraError'/>" data-t-aim="<fmt:message key='barcode.aim'/>"
         data-t-invalid="<fmt:message key='validation.barcode'/>" data-t-own="<fmt:message key='barcode.own'/>" data-t-filled="<fmt:message key='barcode.filled'/>"
         data-t-facts="<fmt:message key='barcode.facts'/>" data-t-none="<fmt:message key='barcode.none'/>" data-t-search="<fmt:message key='barcode.searching'/>" data-t-error="<fmt:message key='barcode.error'/>">
    <h2 class="h5" id="scan-h"><fmt:message key="barcode.heading"/></h2>
    <p class="small text-muted"><fmt:message key="barcode.text"/></p>
    <div class="d-flex flex-wrap gap-2">
        <button type="button" class="btn btn-primary" data-scan-start><i class="bi bi-upc-scan" aria-hidden="true"></i><fmt:message key="barcode.scan"/></button>
        <button type="button" class="btn btn-outline-secondary" data-scan-stop hidden><fmt:message key="barcode.stop"/></button>
    </div>
    <div class="scan-view mt-3" data-scan-view hidden><video playsinline muted aria-label="<fmt:message key='barcode.aim'/>"></video><span aria-hidden="true"></span></div>
    <form class="d-flex gap-2 mt-3" data-scan-form>
        <label class="visually-hidden" for="scan-code"><fmt:message key="barcode.type"/></label>
        <input class="form-control" id="scan-code" inputmode="numeric" autocomplete="off" maxlength="18" placeholder="<fmt:message key='barcode.type'/>">
        <button class="btn btn-outline-primary text-nowrap"><fmt:message key="barcode.find"/></button>
    </form>
    <p class="small mb-0 mt-2" role="status" aria-live="polite" data-scan-status></p>
</section>
