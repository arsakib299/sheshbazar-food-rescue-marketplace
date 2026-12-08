<%@ tag description="Old and new values of a change request" pageEncoding="UTF-8" %>
<%@ attribute name="request" required="true" type="com.sheshbazar.model.ChangeRequest" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<div class="table-responsive">
    <table class="table sb-table change-table mb-0">
        <caption class="visually-hidden"><fmt:message key="change.what"/></caption>
        <thead><tr>
            <th scope="col"><fmt:message key="change.field"/></th>
            <th scope="col"><fmt:message key="change.old"/></th>
            <th scope="col"><fmt:message key="change.new"/></th>
        </tr></thead>
        <tbody>
        <c:forEach items="${request.fields}" var="f">
            <tr>
                <th scope="row" class="fw-normal text-muted"><fmt:message key="change.field.${f.key()}"/></th>
                <td class="change-old"><t:changeValue field="${f.key()}" value="${f.oldValue()}"/></td>
                <td class="change-new"><strong><t:changeValue field="${f.key()}" value="${f.newValue()}"/></strong></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div>
<c:if test="${not empty request.note}">
    <blockquote class="change-note mt-2 mb-0"><i class="bi bi-chat-left-text" aria-hidden="true"></i> <span class="visually-hidden"><fmt:message key="change.noteLabel"/>:</span> <span class="change-note-text"><c:out value="${request.note}"/></span></blockquote>
</c:if>
