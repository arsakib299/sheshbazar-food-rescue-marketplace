<%@ tag description="One navigation link: highlighted and announced as the current page when active" pageEncoding="UTF-8" %>
<%@ attribute name="href" required="true" %>
<%@ attribute name="label" required="true" description="i18n key" %>
<%@ attribute name="name" required="true" description="navigation id compared with the page's active item" %>
<%@ attribute name="active" required="false" %>
<%@ attribute name="icon" required="false" %>
<%@ attribute name="itemClass" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="isActive" value="${active == name}"/>
<li class="nav-item ${itemClass}">
    <a class="nav-link ${isActive ? 'active' : ''}" href="${pageContext.request.contextPath}${href}"
       <c:if test="${isActive}">aria-current="page"</c:if>>
        <c:if test="${not empty icon}"><i class="bi bi-${icon}" aria-hidden="true"></i></c:if><fmt:message key="${label}"/>
    </a>
</li>
