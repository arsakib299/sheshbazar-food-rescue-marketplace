<%@ tag description="Labelled input with inline server-side validation message" pageEncoding="UTF-8" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" description="i18n key" %>
<%@ attribute name="type" required="false" %>
<%@ attribute name="value" required="false" %>
<%@ attribute name="required" required="false" type="java.lang.Boolean" %>
<%@ attribute name="autocomplete" required="false" %>
<%@ attribute name="hint" required="false" description="i18n key for help text" %>
<%@ attribute name="maxlength" required="false" %>
<%@ attribute name="inputmode" required="false" %>
<%@ attribute name="min" required="false" %>
<%@ attribute name="max" required="false" %>
<%@ attribute name="step" required="false" %>
<%@ attribute name="placeholder" required="false" %>
<%@ attribute name="cssClass" required="false" %>
<%@ attribute name="idSuffix" required="false" description="keeps ids unique when a form repeats on a page" %>
<%@ attribute name="noErrors" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="err" value="${noErrors ? null : requestScope.errors[name]}"/>
<c:set var="fid" value="${name}${idSuffix}"/>
<c:set var="val" value="${not empty value ? value : requestScope.form[name]}"/>
<div class="mb-3 ${cssClass}">
    <label class="form-label" for="f-${fid}"><fmt:message key="${label}"/><c:if test="${required}"> <span class="text-danger" aria-hidden="true">*</span></c:if></label>
    <input class="form-control ${not empty err ? 'is-invalid' : ''}" id="f-${fid}" name="${name}"
           type="${empty type ? 'text' : type}" value="<c:out value='${type == "password" ? "" : val}'/>"
           <c:if test="${required}">required aria-required="true"</c:if>
           <c:if test="${not empty autocomplete}">autocomplete="${autocomplete}"</c:if>
           <c:if test="${not empty maxlength}">maxlength="${maxlength}"</c:if>
           <c:if test="${not empty inputmode}">inputmode="${inputmode}"</c:if>
           <c:if test="${not empty min}">min="${min}"</c:if>
           <c:if test="${not empty max}">max="${max}"</c:if>
           <c:if test="${not empty step}">step="${step}"</c:if>
           <c:if test="${not empty placeholder}">placeholder="<c:out value='${placeholder}'/>"</c:if>
           <c:if test="${not empty err or not empty hint}">aria-describedby="<c:if test='${not empty hint}'>h-${fid} </c:if><c:if test='${not empty err}'>e-${fid}</c:if>"</c:if>
           <c:if test="${not empty err}">aria-invalid="true"</c:if>>
    <c:if test="${not empty hint}"><div class="form-text" id="h-${fid}"><fmt:message key="${hint}"/></div></c:if>
    <c:if test="${not empty err}"><div class="invalid-feedback d-block" id="e-${fid}"><fmt:message key="${err}"/></div></c:if>
</div>
