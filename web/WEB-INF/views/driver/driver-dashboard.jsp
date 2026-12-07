<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Deliveries" area="driver" nav="home" scripts="leaflet,route,location">
    <div class="page-head"><div><h1>Hi, <c:out value="${sessionScope.fullName}" /></h1><p class="muted">Claim a delivery, pick it up and drop it off.</p></div></div>

    <div class="layout-split split-driver">
        <div>
            <section class="card">
                <h2>My deliveries</h2>
                <c:choose>
                    <c:when test="${empty deliveries}">
                        <div class="empty" style="padding:24px 0"><div class="big">&#128666;</div><p>Nothing assigned yet. Claim an available delivery to get started.</p></div>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="d" items="${deliveries}">
                            <article class="job delivery">
                                <div class="row row-between"><strong>Order #${d.orderId} &middot; <c:out value="${d.shopName}" /></strong>
                                    <span class="badge badge-${qbf:statusClass(d.orderStatus)}">${qbf:statusLabel(d.orderStatus)}</span></div>
                                <c:if test="${not empty d.scheduledFor}"><p style="margin:8px 0 0"><span class="badge badge-confirmed">&#128339; Drop-off at ${qbf:dateTime(d.scheduledFor)}</span></p></c:if>
                                <div class="stops">
                                    <div class="stop"><strong>Pick up</strong><c:out value="${d.pickupAddress}" /></div>
                                    <div class="stop drop"><strong>Drop off &middot; <c:out value="${d.addressLabel}" /></strong><c:out value="${d.dropAddress}" />
                                        <c:if test="${not empty d.deliveryInstructions}"><br><span class="muted small">Note: <c:out value="${d.deliveryInstructions}" /></span></c:if></div>
                                </div>
                                <p class="small" style="margin-bottom:10px">Customer: <strong><c:out value="${d.customerName}" /></strong>
                                    <c:if test="${not empty d.customerPhone}"> &middot; <a href="tel:<c:out value='${d.customerPhone}' />"><c:out value="${d.customerPhone}" /></a></c:if><br>
                                    Collect cash: <strong>${qbf:money(d.totalAmount)}</strong></p>
                                <div class="row">
                                    <c:choose>
                                        <c:when test="${d.orderStatus == 'OUT_FOR_DELIVERY'}">
                                            <form method="post" action="${ctx}/driver/dashboard"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="deliver"><input type="hidden" name="orderId" value="${d.orderId}"><button class="btn btn-sm" type="submit">Mark delivered</button></form>
                                        </c:when>
                                        <c:when test="${d.orderStatus == 'PENDING'}"><span class="muted small">Waiting for the shop to accept this order.</span></c:when>
                                        <c:otherwise>
                                            <form method="post" action="${ctx}/driver/dashboard"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="pickup"><input type="hidden" name="orderId" value="${d.orderId}"><button class="btn btn-sm btn-orange" type="submit">I picked it up</button></form>
                                        </c:otherwise>
                                    </c:choose>
                                    <button type="button" class="btn btn-outline btn-sm js-show-route" data-keep>Show route</button>
                                    <button type="button" class="btn btn-outline btn-sm js-open-maps" data-keep>Open in Maps</button>
                                    <a class="btn btn-ghost btn-sm" href="${ctx}/messages?orderId=${d.orderId}">&#128172; Message</a>
                                </div>
                                <p class="location-status route-status" aria-live="polite"></p>
                                <div class="route-map" hidden data-pickup="<c:out value='${d.pickupAddress}' />" data-dropoff="<c:out value='${d.dropAddress}' />"
                                     data-pickup-lat="${d.pickupLat}" data-pickup-lng="${d.pickupLng}" data-drop-lat="${d.dropLat}" data-drop-lng="${d.dropLng}"
                                     data-shop="<c:out value='${d.shopName}' />" data-status="${d.orderStatus}" data-country="za" role="region" aria-label="Route: you, then the shop, then the customer"></div>
                                <ol class="route-steps" hidden></ol>
                            </article>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </section>
        </div>
        <div>
            <section class="card">
                <h2>Available deliveries</h2>
                <c:choose>
                    <c:when test="${empty availableDeliveries}"><p class="muted">No unassigned orders right now. New ones show up here.</p></c:when>
                    <c:otherwise>
                        <c:forEach var="d" items="${availableDeliveries}">
                            <div class="job">
                                <div class="row row-between"><strong>Order #${d.orderId}</strong><span class="badge badge-${qbf:statusClass(d.orderStatus)}">${qbf:statusLabel(d.orderStatus)}</span></div>
                                <p class="small muted" style="margin:6px 0"><c:out value="${d.shopName}" /> &rarr; <c:out value="${d.dropSuburb}" /> <c:out value="${d.dropCity}" /></p>
                                <c:if test="${not empty d.scheduledFor}"><p style="margin:0 0 8px"><span class="badge badge-confirmed">&#128339; Drop-off at ${qbf:dateTime(d.scheduledFor)}</span></p></c:if>
                                <form method="post" action="${ctx}/driver/dashboard"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="orderId" value="${d.orderId}"><button class="btn btn-sm" type="submit">Claim delivery</button></form>
                            </div>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </section>
            <section class="card location-panel" style="background:#fff">
                <h2>My location</h2>
                <p class="muted small">Show where you are on a map. Nothing is stored or sent to dispatch. OpenStreetMap receives your coordinates to draw the map.</p>
                <button type="button" class="btn btn-outline btn-sm js-locate" data-keep>Locate me</button>
                <p class="location-status" aria-live="polite"></p>
                <iframe class="location-map" title="Map showing your current location" hidden loading="lazy" referrerpolicy="no-referrer"></iframe>
            </section>
        </div>
    </div>
</t:layout>
