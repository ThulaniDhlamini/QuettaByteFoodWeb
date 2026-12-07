<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Your cart" area="customer" nav="cart">
    <h1>Your cart</h1>
    <c:choose>
        <c:when test="${empty cart}">
            <div class="card empty"><div class="big">&#128722;</div><h2>Your cart is empty</h2><p>Find something tasty and add it here.</p>
                <a class="btn" href="${ctx}/customer/shops">Browse shops</a></div>
        </c:when>
        <c:otherwise>
            <div class="layout-split">
                <section class="card">
                    <c:forEach var="entry" items="${cart}">
                        <c:set var="item" value="${entry.value}" />
                        <div class="line">
                            <div class="line-main">
                                <strong><c:out value="${item.product.productName}" /></strong>
                                <span class="muted small">${qbf:money(item.product.price)} each &middot; ${item.product.stockQuantity} in stock</span>
                            </div>
                            <div class="row">
                                <form class="inline-form" action="${ctx}/customer/cart" method="post">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="update">
                                    <input type="hidden" name="productId" value="${item.product.productId}">
                                    <input class="qty" type="number" name="quantity" min="1" max="${item.product.stockQuantity}" value="${item.quantity}" required aria-label="Quantity">
                                    <button class="btn btn-outline btn-sm" type="submit">Update</button>
                                </form>
                                <strong style="min-width:84px;text-align:right">${qbf:money(item.subtotal)}</strong>
                                <form action="${ctx}/customer/cart" method="post">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="remove">
                                    <input type="hidden" name="productId" value="${item.product.productId}">
                                    <button class="btn btn-danger btn-sm" type="submit" aria-label="Remove ${fn:escapeXml(item.product.productName)}">Remove</button>
                                </form>
                            </div>
                        </div>
                    </c:forEach>
                    <form action="${ctx}/customer/cart" method="post" data-confirm="Remove everything from your cart?" style="margin-top:12px">
                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                        <input type="hidden" name="action" value="clear">
                        <button class="btn btn-ghost btn-sm" type="submit">Clear cart</button>
                    </form>
                </section>
                <aside class="card sticky">
                    <h2>Summary</h2>
                    <div class="sum-row"><span>Subtotal</span><span>${qbf:money(subtotal)}</span></div>
                    <div class="sum-row muted"><span>Delivery</span><span>Added at checkout</span></div>
                    <div class="sum-row sum-total"><span>Estimated total</span><span>${qbf:money(subtotal)}</span></div>
                    <a class="btn btn-block" style="margin-top:16px" href="${ctx}/customer/checkout">Go to checkout</a>
                    <p class="center small" style="text-align:center;margin:12px 0 0"><a href="${ctx}/customer/shops">Keep shopping</a></p>
                </aside>
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
