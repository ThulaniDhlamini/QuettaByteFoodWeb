<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:public title="Create account" heading="Create your account" subtitle="It takes a minute. You pay in cash when your food arrives.">
    <c:if test="${param.expired == '1' && empty error}"><div class="alert alert-info" role="status">The page expired. Please fill it in again.</div></c:if>
    <c:if test="${not empty error}"><div class="alert alert-error" role="alert"><c:out value="${error}" /></div></c:if>
    <form method="post" action="${ctx}/register">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <label for="fullName">Full name</label>
        <input id="fullName" name="fullName" required maxlength="100" autocomplete="name" value="<c:out value='${nameValue}' />">
        <label for="email">Email</label>
        <input id="email" name="email" type="email" required maxlength="150" autocomplete="email" value="<c:out value='${emailValue}' />">
        <label for="phone">Phone <span class="muted">(optional)</span></label>
        <input id="phone" name="phone" type="tel" maxlength="20" autocomplete="tel" value="<c:out value='${phoneValue}' />">
        <label for="password">Password</label>
        <input id="password" name="password" type="password" required minlength="12" maxlength="128" autocomplete="new-password">
        <div class="field-hint">At least 12 characters. A few random words works well.</div>
        <label for="confirmPassword">Confirm password</label>
        <input id="confirmPassword" name="confirmPassword" type="password" required minlength="12" maxlength="128" autocomplete="new-password">
        <button class="btn btn-block" style="margin-top:22px" type="submit">Create account</button>
    </form>
    <p class="auth-links">Already have an account? <a href="${ctx}/login">Sign in</a></p>
</t:public>
