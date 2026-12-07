<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Checkout" area="customer" nav="cart">
    <div class="breadcrumb"><a href="${ctx}/customer/cart">&larr; Back to cart</a></div>
    <h1>Checkout</h1>
    <c:choose>
        <c:when test="${empty addresses}">
            <div class="card empty"><div class="big">&#128205;</div><h2>Add a delivery address first</h2>
                <p>We need to know where to bring your food.</p>
                <a class="btn" href="${ctx}/customer/addresses?returnTo=checkout">Add address</a></div>
        </c:when>
        <c:otherwise>
            <form method="post" action="${ctx}/customer/place-order" class="layout-split">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <div>
                    <section class="card">
                        <div class="row row-between"><h2>1. Delivery address</h2><a class="small" href="${ctx}/customer/addresses?returnTo=checkout">Add or use my location</a></div>
                        <c:forEach var="a" items="${addresses}">
                            <label class="choice">
                                <input type="radio" name="addressId" value="${a.addressId}" required ${selectedAddressId == a.addressId ? 'checked' : ''}>
                                <span><strong><c:out value="${empty a.addressLabel ? 'Delivery address' : a.addressLabel}" /></strong>
                                    <span class="muted"><c:out value="${qbf:address(a.streetAddress, a.suburb, a.city)}" /><c:if test="${not empty a.postalCode}"> <c:out value="${a.postalCode}" /></c:if></span>
                                    <c:if test="${not empty a.deliveryInstructions}"><span class="muted small">Note: <c:out value="${a.deliveryInstructions}" /></span></c:if></span>
                            </label>
                        </c:forEach>
                    </section>
                    <section class="card" id="timeCard">
                        <h2>2. Drop-off time</h2>
                        <label class="choice">
                            <input type="radio" name="deliveryOption" value="asap" checked>
                            <span><strong>As soon as possible</strong><span class="muted">The shop prepares it right away.</span></span>
                        </label>
                        <label class="choice">
                            <input type="radio" name="deliveryOption" value="scheduled">
                            <span><strong>Choose a time</strong><span class="muted">Pick a drop-off at least 2 hours from now (up to 14 days ahead).</span></span>
                        </label>
                        <div id="scheduleBox" hidden>
                            <label for="scheduledFor" style="margin-top:4px">Drop-off date and time</label>
                            <input id="scheduledFor" name="scheduledFor" type="datetime-local" min="${minSchedule}" max="${maxSchedule}" step="300" disabled>
                            <div class="field-hint">Earliest available: <strong id="minHint">${minSchedule}</strong>. Your driver and the shop see this time.</div>
                        </div>
                    </section>
                    <section class="card">
                        <h2>3. Payment</h2>
                        <div class="choice" style="cursor:default;border-color:var(--green);background:var(--green-soft)">
                            <input type="radio" checked disabled aria-label="Cash on delivery">
                            <span><strong>Cash on delivery</strong><span class="muted">Pay the driver when your order arrives.</span></span>
                        </div>
                    </section>
                </div>
                <aside class="card sticky">
                    <h2>Your order</h2>
                    <c:forEach var="entry" items="${cart}">
                        <div class="sum-row"><span>${entry.value.quantity} &times; <c:out value="${entry.value.product.productName}" /></span><span>${qbf:money(entry.value.subtotal)}</span></div>
                    </c:forEach>
                    <div class="sum-row" style="border-top:1px solid var(--line);margin-top:8px;padding-top:12px"><span>Subtotal</span><span>${qbf:money(subtotal)}</span></div>
                    <div class="sum-row"><span>Delivery</span><span>${qbf:money(deliveryFee)}</span></div>
                    <div class="sum-row sum-total"><span>Total</span><span>${qbf:money(total)}</span></div>
                    <button class="btn btn-block btn-orange" style="margin-top:16px" type="submit">Place order</button>
                </aside>
            </form>
        </c:otherwise>
    </c:choose>
</t:layout>
