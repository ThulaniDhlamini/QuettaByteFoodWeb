<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="My profile" area="shop" nav="profile">
    <div class="page-head"><div><h1>My profile</h1><p class="muted">Your personal details and sign-in password.</p></div></div>
    <div class="grid grid-2">
        <section class="card">
            <h2>Personal details</h2>
            <form method="post" action="${ctx}/shop/profile">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="action" value="details">
                <label for="fullName">Full name</label>
                <input id="fullName" name="fullName" required maxlength="100" autocomplete="name" value="<c:out value='${profile.fullName}' />">
                <label for="email">Email</label>
                <input id="email" value="<c:out value='${profile.email}' />" disabled>
                <div class="field-hint">Your email is your sign-in name. Ask an administrator to change it.</div>
                <label for="phone">Phone</label>
                <input id="phone" name="phone" type="tel" maxlength="20" autocomplete="tel" value="<c:out value='${profile.phone}' />">
                <button class="btn" style="margin-top:18px" type="submit">Save details</button>
            </form>
        </section>
        <section class="card" style="margin-top:0">
            <h2>Change password</h2>
            <form method="post" action="${ctx}/shop/profile">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="action" value="password">
                <label for="currentPassword">Current password</label>
                <input id="currentPassword" name="currentPassword" type="password" required autocomplete="current-password">
                <label for="newPassword">New password</label>
                <input id="newPassword" name="newPassword" type="password" required minlength="12" maxlength="128" autocomplete="new-password">
                <div class="field-hint">At least 12 characters.</div>
                <label for="confirmPassword">Confirm new password</label>
                <input id="confirmPassword" name="confirmPassword" type="password" required minlength="12" maxlength="128" autocomplete="new-password">
                <button class="btn" style="margin-top:18px" type="submit">Change password</button>
            </form>
        </section>
    </div>
</t:layout>
