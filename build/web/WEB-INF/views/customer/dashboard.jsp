<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Home" area="customer" nav="home">
    <section class="card hero-card">
        <h1>Hi, <c:out value="${sessionScope.fullName}" />!</h1>
        <p>What would you like to eat today?</p>
        <p style="margin-top:16px"><a class="btn btn-orange" href="${ctx}/customer/shops">Browse shops</a></p>
    </section>

    <section class="grid grid-3" style="margin-top:22px">
        <a class="card tile" href="${ctx}/customer/orders"><div class="icon">&#128230;</div><h3>My orders</h3><p>Track current orders and see past ones.</p></a>
        <a class="card tile" href="${ctx}/customer/addresses"><div class="icon">&#128205;</div><h3>Delivery addresses</h3><p>Save the places you want food delivered.</p></a>
        <a class="card tile" href="${ctx}/customer/cart"><div class="icon">&#128722;</div><h3>Your cart</h3>
            <p><c:choose><c:when test="${cartCount > 0}">${cartCount} item<c:if test="${cartCount != 1}">s</c:if> waiting for checkout.</c:when><c:otherwise>Your cart is empty.</c:otherwise></c:choose></p></a>
    </section>

    <c:if test="${not empty recentOrders}">
        <section class="card" style="margin-top:22px">
            <div class="row row-between"><h2>Recent orders</h2><a href="${ctx}/customer/orders">See all</a></div>
            <c:forEach var="o" items="${recentOrders}">
                <a class="line" href="${ctx}/customer/orders?orderId=${o.orderId}" style="text-decoration:none;color:inherit">
                    <div class="line-main"><strong>Order #${o.orderId} &middot; <c:out value="${o.shopName}" /></strong>
                        <span class="muted small">${qbf:dateTime(o.createdAt)}</span></div>
                    <div class="right"><div><strong>${qbf:money(o.totalAmount)}</strong></div>
                        <span class="badge badge-${qbf:statusClass(o.orderStatus)}">${qbf:statusLabel(o.orderStatus)}</span></div>
                </a>
            </c:forEach>
        </section>
    </c:if>
</t:layout>
