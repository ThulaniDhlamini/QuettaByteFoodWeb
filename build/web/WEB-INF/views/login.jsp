<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:public title="Sign in" heading="Welcome back" subtitle="Sign in to order food, manage your shop or run deliveries.">
    <c:if test="${param.registered == '1'}"><div class="alert alert-success" role="status">Account created. You can sign in now.</div></c:if>
    <c:if test="${param.loggedout == '1'}"><div class="alert alert-info" role="status">You have been signed out.</div></c:if>
    <c:if test="${param.expired == '1' && empty error}"><div class="alert alert-info" role="status">Your session expired. Please sign in again.</div></c:if>
    <c:if test="${not empty error}"><div class="alert alert-error" role="alert"><c:out value="${error}" /></div></c:if>
    <form method="post" action="${ctx}/login" autocomplete="on">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <label for="email">Email</label>
        <input id="email" name="email" type="email" required autofocus autocomplete="username" value="<c:out value='${emailValue}' />">
        <label for="password">Password</label>
        <input id="password" name="password" type="password" required autocomplete="current-password">
        <button class="btn btn-block" style="margin-top:22px" type="submit">Sign in</button>
    </form>
    <p class="auth-links">New here? <a href="${ctx}/register">Create an account</a> &middot; <a href="${ctx}/">Home</a></p>
</t:public>
