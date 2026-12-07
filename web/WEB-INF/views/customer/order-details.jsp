<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="st" value="${order.orderStatus}" />
<c:set var="step" value="${st == 'CONFIRMED' ? 1 : st == 'PREPARING' ? 2 : st == 'OUT_FOR_DELIVERY' ? 3 : st == 'DELIVERED' ? 4 : 0}" />
<c:set var="active" value="${st == 'PENDING' || st == 'CONFIRMED' || st == 'PREPARING' || st == 'OUT_FOR_DELIVERY'}" />
<t:layout title="Order #${order.orderId}" area="customer" nav="orders" refresh="${active ? 30 : ''}">
    <div class="breadcrumb"><a href="${ctx}/customer/orders">&larr; My orders</a></div>
    <div class="page-head">
        <div><h1>Order #${order.orderId}</h1><p class="muted"><c:out value="${order.shopName}" /> &middot; ${qbf:dateTime(order.createdAt)}</p></div>
        <span class="badge badge-${qbf:statusClass(st)}" style="font-size:.9rem;padding:6px 14px">${qbf:statusLabel(st)}</span>
    </div>

    <section class="card">
        <h2>Delivery progress</h2>
        <c:choose>
            <c:when test="${st == 'CANCELLED'}"><p class="muted">This order was cancelled.</p></c:when>
            <c:otherwise>
                <div class="tracker" aria-label="Order progress">
                    <div class="step ${step > 0 ? 'done' : 'current'}">Placed</div>
                    <div class="step ${step > 1 ? 'done' : step == 1 ? 'current' : ''}">Confirmed</div>
                    <div class="step ${step > 2 ? 'done' : step == 2 ? 'current' : ''}">Preparing</div>
                    <div class="step ${step > 3 ? 'done' : step == 3 ? 'current' : ''}">On the way</div>
                    <div class="step ${step == 4 ? 'done' : ''}">Delivered</div>
                </div>
                <c:if test="${active}"><p class="muted small" style="margin:10px 0 0">This page refreshes by itself every 30 seconds.</p></c:if>
            </c:otherwise>
        </c:choose>
        <c:if test="${st != 'CANCELLED'}"><p style="margin:14px 0 0"><a class="btn btn-outline btn-sm" href="${ctx}/messages?orderId=${order.orderId}">&#128172; Message the shop or driver</a></p></c:if>
        <c:if test="${st == 'PENDING'}">
            <form action="${ctx}/customer/orders" method="post" data-confirm="Cancel this order?" style="margin-top:14px">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="action" value="cancel">
                <input type="hidden" name="orderId" value="${order.orderId}">
                <button class="btn btn-danger btn-sm" type="submit">Cancel order</button>
                <span class="muted small">You can cancel until the shop accepts it.</span>
            </form>
        </c:if>
    </section>

    <section class="grid grid-2" style="margin-top:18px">
        <div class="card" style="margin:0">
            <h2>Items</h2>
            <c:forEach var="i" items="${order.items}">
                <div class="line"><div class="line-main"><strong>${i.quantity} &times; <c:out value="${i.productName}" /></strong><span class="muted small">${qbf:money(i.unitPrice)} each</span></div><strong>${qbf:money(i.lineTotal)}</strong></div>
            </c:forEach>
            <c:if test="${empty order.items}"><p class="muted">No items were found for this order.</p></c:if>
            <div class="sum-row" style="margin-top:8px"><span>Subtotal</span><span>${qbf:money(order.subtotal)}</span></div>
            <div class="sum-row"><span>Delivery</span><span>${qbf:money(order.deliveryFee)}</span></div>
            <div class="sum-row sum-total"><span>Total</span><span>${qbf:money(order.totalAmount)}</span></div>
        </div>
        <div class="card" style="margin:0">
            <h2>Delivery &amp; payment</h2>
            <p><strong><c:out value="${order.addressLabel}" /></strong><br><span class="muted"><c:out value="${order.addressLine}" /></span></p>
            <p><strong>Drop-off time</strong><br><c:choose><c:when test="${not empty order.scheduledFor}"><span class="badge badge-confirmed">&#128339; ${qbf:dateTime(order.scheduledFor)}</span></c:when><c:otherwise><span class="muted">As soon as possible</span></c:otherwise></c:choose></p>
            <p><strong>Cash on delivery</strong><br>
                <span class="badge badge-${qbf:statusClass(order.paymentStatus)}"><c:out value="${qbf:statusLabel(order.paymentStatus)}" /></span></p>
        </div>
    </section>
</t:layout>
