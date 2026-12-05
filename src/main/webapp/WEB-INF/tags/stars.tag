<%@ tag description="Five stars, filled up to the rating (1-5), with the number for screen readers" pageEncoding="UTF-8" %>
<%@ attribute name="value" required="true" type="java.lang.Integer" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<span class="stars" role="img" aria-label="<fmt:message key='review.outOf5'><fmt:param value='${value}'/></fmt:message>"><c:forEach begin="1" end="5" var="n"><i class="bi ${n <= value ? 'bi-star-fill' : 'bi-star'}" aria-hidden="true"></i></c:forEach></span>
