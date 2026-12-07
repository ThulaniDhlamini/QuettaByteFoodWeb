<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Orders" area="admin" nav="orders" wide="true">
    <div class="page-head"><div><h1>Orders</h1><p class="muted">Newest first. Showing up to ${maxRows} orders.</p></div></div>
    <nav class="tabs" aria-label="Filter by status">
        <a class="tab ${empty statusFilter ? 'active' : ''}" href="${ctx}/admin/orders">All</a>
        <c:forEach var="s" items="PENDING,CONFIRMED,PREPARING,OUT_FOR_DELIVERY,DELIVERED,CANCELLED">
            <a class="tab ${statusFilter == s ? 'active' : ''}" href="${ctx}/admin/orders?status=${s}">${qbf:statusLabel(s)}</a>
        </c:forEach>
    </nav>

    <c:if test="${not empty selectedOrderId}">
        <section class="card" style="margin-bottom:18px">
            <div class="row row-between"><h2>Items in order #${selectedOrderId}</h2><a href="${ctx}/admin/orders${empty statusFilter ? '' : '?status='}${statusFilter}">Close</a></div>
            <c:choose>
                <c:when test="${empty orderItems}"><p class="muted">No items found for this order.</p></c:when>
                <c:otherwise>
                    <div class="table-wrap"><table>
                        <thead><tr><th>Item</th><th class="num">Qty</th><th class="num">Unit price</th><th class="num">Total</th></tr></thead>
                        <tbody><c:forEach var="i" items="${orderItems}"><tr><td><c:out value="${i.productName}" /></td><td class="num">${i.quantity}</td><td class="num">${qbf:money(i.unitPrice)}</td><td class="num">${qbf:money(i.lineTotal)}</td></tr></c:forEach></tbody>
                    </table></div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>

    <div class="table-wrap">
        <table>
            <thead><tr><th>Order</th><th>Customer</th><th>Shop</th><th>Placed</th><th class="num">Total</th><th>Status</th><th>Change status</th><th></th></tr></thead>
            <tbody>
            <c:if test="${empty orders}"><tr><td colspan="8" class="empty">No orders found.</td></tr></c:if>
            <c:forEach var="o" items="${orders}">
                <tr>
                    <td><a href="${ctx}/admin/orders?orderId=${o.orderId}${empty statusFilter ? '' : '&status='}${statusFilter}"><strong>#${o.orderId}</strong></a></td>
                    <td><c:out value="${o.customerName}" /><div class="muted small"><c:out value="${o.customerEmail}" /></div></td>
                    <td><c:out value="${o.shopName}" /></td>
                    <td class="small">${qbf:dateTime(o.createdAt)}<c:if test="${not empty o.scheduledFor}"><div style="color:var(--blue);font-weight:600">&#128339; Drop-off ${qbf:dateTime(o.scheduledFor)}</div></c:if></td>
                    <td class="num"><strong>${qbf:money(o.totalAmount)}</strong></td>
                    <td><span class="badge badge-${qbf:statusClass(o.status)}">${qbf:statusLabel(o.status)}</span></td>
                    <td>
                        <c:choose>
                            <c:when test="${o.status == 'CANCELLED'}"><span class="muted small">Cancelled orders stay cancelled</span></c:when>
                            <c:otherwise>
                                <form class="inline-form" method="post" action="${ctx}/admin/orders">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="orderId" value="${o.orderId}">
                                    <input type="hidden" name="filter" value="${statusFilter}">
                                    <select name="status" aria-label="Status for order ${o.orderId}">
                                        <c:forEach var="s" items="PENDING,CONFIRMED,PREPARING,OUT_FOR_DELIVERY,DELIVERED,CANCELLED">
                                            <option value="${s}" ${o.status == s ? 'selected' : ''}>${qbf:statusLabel(s)}</option>
                                        </c:forEach>
                                    </select>
                                    <button class="btn btn-outline btn-sm" type="submit">Update</button>
                                </form>
                            </c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <form method="post" action="${ctx}/admin/orders" data-confirm="Permanently delete order #${o.orderId} and its items and payment? This cannot be undone.">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="action" value="delete">
                            <input type="hidden" name="orderId" value="${o.orderId}">
                            <input type="hidden" name="filter" value="${statusFilter}">
                            <button class="btn btn-danger btn-sm" type="submit">Delete</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</t:layout>
