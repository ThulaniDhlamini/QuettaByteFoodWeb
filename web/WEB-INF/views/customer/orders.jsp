<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="My orders" area="customer" nav="orders">
    <div class="page-head"><div><h1>My orders</h1><p class="muted">Your most recent orders come first.</p></div></div>
    <c:choose>
        <c:when test="${empty orders}">
            <div class="card empty"><div class="big">&#128230;</div><h2>No orders yet</h2><p>When you place an order it will show up here.</p>
                <a class="btn" href="${ctx}/customer/shops">Browse shops</a></div>
        </c:when>
        <c:otherwise>
            <section class="card">
                <c:forEach var="o" items="${orders}">
                    <a class="line" href="${ctx}/customer/orders?orderId=${o.orderId}" style="text-decoration:none;color:inherit">
                        <div class="line-main"><strong>Order #${o.orderId} &middot; <c:out value="${o.shopName}" /></strong>
                            <span class="muted small">${qbf:dateTime(o.createdAt)}</span>
                            <c:if test="${not empty o.scheduledFor}"><span class="small" style="color:var(--blue);font-weight:600">&#128339; Drop-off ${qbf:dateTime(o.scheduledFor)}</span></c:if></div>
                        <div class="right"><strong>${qbf:money(o.totalAmount)}</strong><br>
                            <span class="badge badge-${qbf:statusClass(o.orderStatus)}">${qbf:statusLabel(o.orderStatus)}</span></div>
                    </a>
                </c:forEach>
            </section>
        </c:otherwise>
    </c:choose>
</t:layout>
