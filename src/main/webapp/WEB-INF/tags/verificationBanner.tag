<%@ tag description="Explains the seller's verification status and the next step" pageEncoding="UTF-8" %>
<%@ attribute name="seller" required="true" type="com.sheshbazar.model.Seller" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
    <c:when test="${seller.status == 'PENDING' and not empty seller.adminNote}">
        <div class="alert alert-warning" role="status"><i class="bi bi-chat-left-text" aria-hidden="true"></i>
            <div>
                <strong><fmt:message key="verify.infoRequested"/></strong>
                <p class="mb-2"><c:out value="${seller.adminNote}"/></p>
                <div class="d-flex gap-2 flex-wrap">
                    <a class="btn btn-sm btn-outline-primary" href="${ctx}/seller/shop"><fmt:message key="verify.editShop"/></a>
                    <form method="post" action="${ctx}/seller/shop"><t:csrf/>
                        <button class="btn btn-sm btn-primary" name="action" value="resubmit"><fmt:message key="verify.updated"/></button>
                    </form>
                </div>
            </div>
        </div>
    </c:when>
    <c:when test="${seller.status == 'PENDING'}">
        <div class="alert alert-info" role="status"><i class="bi bi-hourglass-split" aria-hidden="true"></i>
            <div><strong><fmt:message key="verify.pending"/></strong> <fmt:message key="verify.pendingText"/>
                <c:if test="${not seller.mobileVerified}">
                    <a href="${ctx}/verify-mobile"><fmt:message key="verify.verifyMobileFirst"/></a>
                </c:if>
            </div>
        </div>
    </c:when>
    <c:when test="${seller.status == 'REJECTED'}">
        <div class="alert alert-danger" role="status"><i class="bi bi-x-octagon" aria-hidden="true"></i>
            <div>
                <strong><fmt:message key="verify.rejected"/></strong>
                <c:if test="${not empty seller.adminNote}"><p class="mb-2"><fmt:message key="common.reason"/>: <c:out value="${seller.adminNote}"/></p></c:if>
                <div class="d-flex gap-2 flex-wrap">
                    <a class="btn btn-sm btn-outline-primary" href="${ctx}/seller/shop"><fmt:message key="verify.editShop"/></a>
                    <form method="post" action="${ctx}/seller/shop"><t:csrf/>
                        <button class="btn btn-sm btn-primary" name="action" value="resubmit"><fmt:message key="verify.resubmit"/></button>
                    </form>
                </div>
            </div>
        </div>
    </c:when>
    <c:when test="${seller.status == 'SUSPENDED'}">
        <div class="alert alert-danger" role="status"><i class="bi bi-pause-circle" aria-hidden="true"></i>
            <div><strong><fmt:message key="verify.suspended"/></strong>
                <c:if test="${not empty seller.adminNote}"> <fmt:message key="common.reason"/>: <c:out value="${seller.adminNote}"/></c:if>
            </div>
        </div>
    </c:when>
</c:choose>
