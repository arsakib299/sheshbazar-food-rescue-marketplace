<%@ tag description="Table of donations" pageEncoding="UTF-8" %>
<%@ attribute name="items" required="true" type="java.util.List" %>
<%@ attribute name="showShop" required="false" type="java.lang.Boolean" %>
<%@ attribute name="askAnother" required="false" type="java.util.Map" description="listing ids that can still be offered to another organisation" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="sb" uri="https://sheshbazar.local/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<div class="sb-card"><div class="table-responsive">
    <table class="table sb-table mb-0">
        <caption class="visually-hidden"><fmt:message key="donations.title"/></caption>
        <thead><tr>
            <th scope="col"><fmt:message key="common.date"/></th>
            <c:if test="${showShop}"><th scope="col"><fmt:message key="field.shopName"/></th></c:if>
            <th scope="col"><fmt:message key="donations.food"/></th>
            <th scope="col"><fmt:message key="donations.partner"/></th>
            <th scope="col"><fmt:message key="common.status"/></th>
        </tr></thead>
        <tbody>
        <c:forEach items="${items}" var="d">
            <tr>
                <td class="small nowrap">${sb:dateTime(d.createdAt)}</td>
                <c:if test="${showShop}"><td><c:out value="${d.shop.name}"/></td></c:if>
                <td>${d.quantity} × <c:out value="${d.title}"/></td>
                <td><c:out value="${d.partnerNames}"/></td>
                <td><t:status value="${d.status}" prefix="status.donation"/>
                    <c:if test="${d.untaken and not empty askAnother and askAnother[d.listingId]}">
                        <div class="mt-1"><a class="btn btn-sm btn-outline-primary text-nowrap" href="${pageContext.request.contextPath}/seller/donate?listing=${d.listingId}"><fmt:message key="donations.askAnother"/></a></div>
                    </c:if></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div></div>
