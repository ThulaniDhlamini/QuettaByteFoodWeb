<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="People" area="admin" nav="users" wide="true">
    <div class="page-head"><div><h1>People</h1><p class="muted">Everyone with an account on the platform.</p></div></div>
    <div class="layout-split split-side">
        <div>
            <nav class="tabs" aria-label="Filter by role">
                <a class="tab ${empty roleFilter ? 'active' : ''}" href="${ctx}/admin/users">Everyone</a>
                <a class="tab ${roleFilter == 'CUSTOMER' ? 'active' : ''}" href="${ctx}/admin/users?role=CUSTOMER">Customers</a>
                <a class="tab ${roleFilter == 'SHOP_OWNER' ? 'active' : ''}" href="${ctx}/admin/users?role=SHOP_OWNER">Shop owners</a>
                <a class="tab ${roleFilter == 'DRIVER' ? 'active' : ''}" href="${ctx}/admin/users?role=DRIVER">Drivers</a>
                <a class="tab ${roleFilter == 'ADMIN' ? 'active' : ''}" href="${ctx}/admin/users?role=ADMIN">Admins</a>
            </nav>
            <div class="table-wrap"><table>
                <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Role</th></tr></thead>
                <tbody>
                <c:if test="${empty users}"><tr><td colspan="4" class="empty">No one here yet.</td></tr></c:if>
                <c:forEach var="u" items="${users}">
                    <tr><td><strong><c:out value="${u.fullName}" /></strong></td><td><c:out value="${u.email}" /></td><td><c:out value="${u.phone}" /></td>
                        <td><span class="badge"><c:out value="${qbf:statusLabel(u.role)}" /></span></td></tr>
                </c:forEach>
                </tbody>
            </table></div>
        </div>
        <aside class="card">
            <h2>Add a driver or shop owner</h2>
            <form method="post" action="${ctx}/admin/users">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <label for="role">Role</label>
                <select id="role" name="role" required><option value="DRIVER">Driver</option><option value="SHOP_OWNER">Shop owner</option></select>
                <label for="fullName">Full name</label><input id="fullName" name="fullName" required maxlength="100">
                <label for="email">Email</label><input id="email" name="email" type="email" required maxlength="150">
                <label for="phone">Phone</label><input id="phone" name="phone" type="tel" maxlength="20">
                <label for="password">Temporary password</label><input id="password" name="password" type="text" required minlength="12" maxlength="128" autocomplete="off">
                <div class="field-hint">At least 12 characters. Share it securely and ask them to keep it private.</div>
                <button class="btn btn-block" style="margin-top:16px" type="submit">Create account</button>
            </form>
        </aside>
    </div>
</t:layout>
