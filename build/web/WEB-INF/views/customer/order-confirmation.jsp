<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Order placed" area="customer" nav="orders">
    <div class="card" style="max-width:560px;margin:20px auto;text-align:center">
        <div style="font-size:3.4rem">&#127881;</div>
        <h1>Order placed!</h1>
        <p class="muted">Thank you. <strong><c:out value="${order.shopName}" /></strong> will confirm your order shortly.</p>
        <div class="card" style="background:#f8faf8;text-align:left;margin:18px 0">
            <div class="sum-row"><span>Order number</span><strong>#${order.orderId}</strong></div>
            <div class="sum-row"><span>Total to pay</span><strong>${qbf:money(order.totalAmount)}</strong></div>
            <div class="sum-row"><span>Payment</span><span>Cash on delivery</span></div>
            <div class="sum-row"><span>Drop-off time</span><strong><c:choose><c:when test="${not empty order.scheduledFor}">${qbf:dateTime(order.scheduledFor)}</c:when><c:otherwise>As soon as possible</c:otherwise></c:choose></strong></div>
            <div class="sum-row"><span>Delivering to</span><span style="text-align:right"><c:out value="${order.addressLine}" /></span></div>
        </div>
        <div class="row" style="justify-content:center">
            <a class="btn" href="${ctx}/customer/orders?orderId=${order.orderId}">Track my order</a>
            <a class="btn btn-ghost" href="${ctx}/customer/shops">Order more</a>
        </div>
    </div>
</t:layout>
