<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="code" value="${requestScope['javax.servlet.error.status_code']}" />
<c:set var="msg" value="${requestScope['javax.servlet.error.message']}" />
<t:public title="Something went wrong">
    <div class="error-code"><c:out value="${empty code ? 'Oops' : code}" /></div>
    <h1>
        <c:choose>
            <c:when test="${code == 404}">We could not find that page</c:when>
            <c:when test="${code == 403}">You cannot open this page</c:when>
            <c:when test="${code == 400}">That request did not look right</c:when>
            <c:otherwise>Something went wrong on our side</c:otherwise>
        </c:choose>
    </h1>
    <%-- Only show our own friendly messages, never technical details. --%>
    <c:if test="${(code == 400 || code == 403 || code == 404 || code == 409) && not empty msg}"><p class="muted"><c:out value="${msg}" /></p></c:if>
    <c:if test="${code == 500 || empty code}"><p class="muted">Please try again in a moment. If it keeps happening, tell the shop or support team.</p></c:if>
    <div class="row" style="margin-top:18px">
        <a class="btn" href="${ctx}/login">Go to my account</a>
        <a class="btn btn-ghost" href="${ctx}/">Home</a>
    </div>
</t:public>
