<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Admin overview" area="admin" nav="home">
    <div class="page-head"><div><h1>Overview</h1><p class="muted">How the platform is doing right now.</p></div></div>
    <section class="grid grid-4">
        <a class="card stat tile ${pendingOrders > 0 ? 'warn' : ''}" href="${ctx}/admin/orders?status=PENDING"><div class="label">Waiting orders</div><div class="value">${pendingOrders}</div><div class="hint">Pending shop acceptance</div></a>
        <a class="card stat tile" href="${ctx}/admin/orders"><div class="label">Orders in progress</div><div class="value">${activeOrders}</div><div class="hint">${totalOrders} orders in total</div></a>
        <div class="card stat"><div class="label">Delivered revenue</div><div class="value">${qbf:money(revenue)}</div><div class="hint">Cash orders marked delivered</div></div>
        <a class="card stat tile" href="${ctx}/admin/users?role=CUSTOMER"><div class="label">Customers</div><div class="value">${totalCustomers}</div><div class="hint">${totalDrivers} driver<c:if test="${totalDrivers != 1}">s</c:if></div></a>
    </section>
    <section class="grid grid-2" style="margin-top:18px">
        <a class="card stat tile ${pendingShops > 0 ? 'warn' : ''}" href="${ctx}/admin/shops"><div class="label">Shops</div><div class="value">${totalShops}</div><div class="hint">${pendingShops} awaiting approval</div></a>
        <a class="card stat tile" href="${ctx}/admin/users"><div class="label">People</div><div class="value">Manage</div><div class="hint">Create driver and shop owner accounts</div></a>
    </section>
    <section class="card" style="margin-top:18px">
        <div class="row row-between"><h2>Latest orders</h2><a href="${ctx}/admin/orders">All orders</a></div>
        <c:choose>
            <c:when test="${empty recentOrders}"><p class="muted">No orders yet.</p></c:when>
            <c:otherwise>
                <c:forEach var="o" items="${recentOrders}">
                    <a class="line" href="${ctx}/admin/orders?orderId=${o.orderId}" style="text-decoration:none;color:inherit">
                        <div class="line-main"><strong>#${o.orderId} &middot; <c:out value="${o.customerName}" /></strong><span class="muted small"><c:out value="${o.shopName}" /> &middot; ${qbf:dateTime(o.createdAt)}</span></div>
                        <div class="right"><strong>${qbf:money(o.total)}</strong><br><span class="badge badge-${qbf:statusClass(o.status)}">${qbf:statusLabel(o.status)}</span></div>
                    </a>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </section>
</t:layout>
