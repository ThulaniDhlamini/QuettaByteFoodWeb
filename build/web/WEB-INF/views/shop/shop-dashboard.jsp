<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Shop dashboard" area="shop" nav="home" scripts="location">
    <div class="page-head"><div><h1>Your shop</h1><p class="muted">Handle orders, manage your menu and store details, and open or close for business.</p></div></div>
    <c:if test="${empty shops}">
        <div class="card empty"><div class="big">&#127978;</div><h2>No shop linked to your account yet</h2><p>Ask an administrator to assign your shop to you.</p></div>
    </c:if>
    <c:if test="${not empty shops}">
    <section class="card">
        <h2>Orders</h2>
        <c:choose>
            <c:when test="${empty orders}"><p class="muted">No orders yet. New orders appear here.</p></c:when>
            <c:otherwise>
                <c:forEach var="o" items="${orders}">
                    <div class="job">
                        <div class="row row-between">
                            <strong>Order #${o.orderId} &middot; <c:out value="${o.customerName}" /></strong>
                            <span class="badge badge-${qbf:statusClass(o.orderStatus)}">${qbf:statusLabel(o.orderStatus)}</span>
                        </div>
                        <p class="muted small" style="margin:6px 0">${qbf:dateTime(o.createdAt)} &middot; ${qbf:money(o.totalAmount)} &middot; <c:out value="${o.shopName}" /></p>
                        <c:if test="${not empty o.scheduledFor}"><p style="margin:0 0 6px"><span class="badge badge-confirmed">&#128339; Drop-off requested: ${qbf:dateTime(o.scheduledFor)}</span></p></c:if>
                        <p style="margin-bottom:10px"><c:out value="${o.itemsText}" /></p>
                        <c:if test="${o.orderStatus == 'OUT_FOR_DELIVERY' || o.orderStatus == 'DELIVERED'}"><p style="margin:0 0 6px"><a class="small" href="${ctx}/messages?orderId=${o.orderId}">&#128172; Messages for this order</a></p></c:if>
                        <c:if test="${o.orderStatus == 'PENDING' || o.orderStatus == 'CONFIRMED' || o.orderStatus == 'PREPARING'}">
                            <div class="row">
                                <a class="btn btn-outline btn-sm" href="${ctx}/messages?orderId=${o.orderId}">&#128172; Message</a>
                                <c:if test="${o.orderStatus == 'PENDING'}">
                                    <form method="post" action="${ctx}/shop/dashboard"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="orderStatus"><input type="hidden" name="orderId" value="${o.orderId}"><input type="hidden" name="status" value="CONFIRMED"><button class="btn btn-sm" type="submit">Accept order</button></form>
                                </c:if>
                                <c:if test="${o.orderStatus == 'CONFIRMED'}">
                                    <form method="post" action="${ctx}/shop/dashboard"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="orderStatus"><input type="hidden" name="orderId" value="${o.orderId}"><input type="hidden" name="status" value="PREPARING"><button class="btn btn-sm" type="submit">Start preparing</button></form>
                                </c:if>
                                <form method="post" action="${ctx}/shop/dashboard" data-confirm="Cancel this order? The stock will be put back."><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="orderStatus"><input type="hidden" name="orderId" value="${o.orderId}"><input type="hidden" name="status" value="CANCELLED"><button class="btn btn-danger btn-sm" type="submit">Cancel</button></form>
                            </div>
                        </c:if>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </section>

    <c:forEach var="shop" items="${shops}">
        <section class="card">
            <div class="row row-between" style="margin-bottom:6px">
                <div class="row"><h2 style="margin:0"><c:out value="${shop.shopName}" /></h2>
                    <span class="badge ${shop.approved ? 'badge-approved' : 'badge-pending'}">${shop.approved ? 'Approved' : 'Awaiting approval'}</span>
                    <span class="badge ${shop.open ? 'badge-open' : 'badge-closed'}">${shop.open ? 'Open for orders' : 'Closed'}</span></div>
                <form method="post" action="${ctx}/shop/dashboard">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="toggleOpen">
                    <input type="hidden" name="shopId" value="${shop.shopId}">
                    <input type="hidden" name="open" value="${not shop.open}">
                    <button class="btn ${shop.open ? 'btn-ghost' : ''} btn-sm" type="submit" ${(not shop.open and not shop.approved) ? 'disabled' : ''}>${shop.open ? 'Close shop' : 'Open shop'}</button>
                </form>
            </div>
            <c:if test="${not shop.approved}"><div class="alert alert-info">An administrator must approve your shop before customers can see it.</div></c:if>

            <h3>Menu</h3>
            <c:set var="hasItems" value="false" />
            <c:forEach var="p" items="${products}">
                <c:if test="${p.shopId == shop.shopId}">
                    <c:set var="hasItems" value="true" />
                    <div class="menu-row">
                        <div><strong><c:out value="${p.productName}" /></strong>
                            <span class="badge ${p.available && p.stockQuantity > 0 ? 'badge-open' : 'badge-closed'}">${p.available ? (p.stockQuantity > 0 ? 'On menu' : 'Sold out') : 'Hidden'}</span></div>
                        <form method="post" action="${ctx}/shop/dashboard">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="action" value="updateProduct">
                            <input type="hidden" name="productId" value="${p.productId}">
                            <label class="check" style="font-size:.85rem">R <input type="number" name="price" min="0.01" step="0.01" value="${p.price}" required aria-label="Price of ${fn:escapeXml(p.productName)}"></label>
                            <label class="check" style="font-size:.85rem">Stock <input type="number" name="stockQuantity" min="0" step="1" value="${p.stockQuantity}" required aria-label="Stock of ${fn:escapeXml(p.productName)}"></label>
                            <label class="check"><input type="checkbox" name="available" value="true" ${p.available ? 'checked' : ''}> Visible</label>
                            <button class="btn btn-outline btn-sm" type="submit">Save</button>
                        </form>
                        <details style="grid-column:1/-1">
                            <summary class="small" style="cursor:pointer;font-weight:600">Edit details or remove</summary>
                            <form method="post" action="${ctx}/shop/dashboard" class="form-grid" style="margin-top:8px">
                                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="editProduct">
                                <input type="hidden" name="productId" value="${p.productId}">
                                <div><label for="en-${p.productId}">Name</label><input id="en-${p.productId}" name="productName" maxlength="120" required value="<c:out value='${p.productName}' />"></div>
                                <div><label for="ei-${p.productId}">Photo link (https://)</label><input id="ei-${p.productId}" name="imageUrl" type="url" maxlength="1000" value="<c:out value='${p.imageUrl}' />"></div>
                                <div class="full"><label for="ed-${p.productId}">Description</label><input id="ed-${p.productId}" name="description" maxlength="1000" value="<c:out value='${p.description}' />"></div>
                                <div class="full row"><button class="btn btn-sm" type="submit">Save details</button></div>
                            </form>
                            <form method="post" action="${ctx}/shop/dashboard" data-confirm="Remove this item from your menu?" style="margin:8px 0 12px">
                                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="deleteProduct">
                                <input type="hidden" name="productId" value="${p.productId}">
                                <button class="btn btn-danger btn-sm" type="submit">Remove item</button>
                            </form>
                        </details>
                    </div>
                </c:if>
            </c:forEach>
            <c:if test="${hasItems == 'false'}"><p class="muted">No menu items yet. Add your first one below.</p></c:if>

            <details class="fold">
                <summary>Add a menu item</summary>
                <form method="post" action="${ctx}/shop/dashboard" class="form-grid" style="padding-bottom:14px">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="addProduct">
                    <input type="hidden" name="shopId" value="${shop.shopId}">
                    <div><label for="pn-${shop.shopId}">Item name *</label><input id="pn-${shop.shopId}" name="productName" maxlength="120" required></div>
                    <div><label for="cat-${shop.shopId}">Category *</label>
                        <c:choose>
                            <c:when test="${not empty categories}">
                                <select id="cat-${shop.shopId}" name="categoryId" required>
                                    <c:forEach var="cat" items="${categories}"><option value="${cat.categoryId}"><c:out value="${cat.name}" /></option></c:forEach>
                                </select>
                            </c:when>
                            <c:otherwise><input id="cat-${shop.shopId}" name="categoryId" type="number" min="1" step="1" required placeholder="Category ID"></c:otherwise>
                        </c:choose></div>
                    <div><label for="pr-${shop.shopId}">Price (R) *</label><input id="pr-${shop.shopId}" name="price" type="number" min="0.01" step="0.01" required></div>
                    <div><label for="st-${shop.shopId}">Stock *</label><input id="st-${shop.shopId}" name="stockQuantity" type="number" min="0" step="1" required></div>
                    <div class="full"><label for="ds-${shop.shopId}">Description</label><input id="ds-${shop.shopId}" name="description" maxlength="1000"></div>
                    <div class="full"><label for="im-${shop.shopId}">Photo link (https://)</label><input id="im-${shop.shopId}" name="imageUrl" type="url" pattern="https://.*" maxlength="1000" placeholder="https://example.com/photo.jpg"></div>
                    <div class="full"><button class="btn" type="submit">Add to menu</button></div>
                </form>
            </details>

            <details class="fold">
                <summary>Shop details &amp; pickup address</summary>
                <form method="post" action="${ctx}/shop/dashboard" style="padding-bottom:14px">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="saveShop">
                    <input type="hidden" name="shopId" value="${shop.shopId}">
                    <label for="sn-${shop.shopId}">Shop name *</label><input id="sn-${shop.shopId}" name="shopName" maxlength="120" required value="<c:out value='${shop.shopName}' />">
                    <label for="sd-${shop.shopId}">About your shop</label><textarea id="sd-${shop.shopId}" name="description" rows="2" maxlength="500" placeholder="What do you sell? Customers see this on the shop card."><c:out value='${shop.description}' /></textarea>
                    <input type="hidden" name="latitude" value="">
                    <input type="hidden" name="longitude" value="">
                    <div class="location-panel address-picker" data-country="za" style="margin-top:14px">
                        <label for="as-${shop.shopId}" style="margin-top:0">Find your shop on the map</label>
                        <input id="as-${shop.shopId}" class="js-address-search" type="search" autocomplete="off" placeholder="Start typing your shop's street or suburb">
                        <ul class="search-results" hidden></ul>
                        <div class="row" style="margin-top:10px"><button type="button" class="btn btn-outline btn-sm js-locate" data-keep>&#128205; Use my current location</button></div>
                        <p class="location-status" aria-live="polite">Pick a result so drivers can find your pickup point.</p>
                        <iframe class="location-map" title="Map for this shop pickup location" hidden loading="lazy" referrerpolicy="no-referrer"></iframe>
                    </div>
                    <label for="sa-${shop.shopId}">Street address *</label><input id="sa-${shop.shopId}" name="streetAddress" maxlength="255" required value="<c:out value='${shop.streetAddress}' />">
                    <div class="form-grid">
                        <div><label for="su-${shop.shopId}">Suburb</label><input id="su-${shop.shopId}" name="suburb" maxlength="100" value="<c:out value='${shop.suburb}' />"></div>
                        <div><label for="ci-${shop.shopId}">City *</label><input id="ci-${shop.shopId}" name="city" maxlength="100" required value="<c:out value='${shop.city}' />"></div>
                    </div>
                    <button class="btn" style="margin-top:14px" type="submit">Save shop details</button>
                </form>
            </details>
        </section>
    </c:forEach>
    </c:if>
</t:layout>
