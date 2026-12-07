<%@ tag description="Page layout for signed-in pages" pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="area" required="true" description="customer, shop, driver or admin" %>
<%@ attribute name="nav" required="false" description="key of the active nav link" %>
<%@ attribute name="refresh" required="false" description="auto-refresh seconds" %>
<%@ attribute name="scripts" required="false" description="comma-separated names of /assets/js files, or leaflet" %>
<%@ attribute name="wide" required="false" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#168653">
    <title><c:out value="${title}" /> | QuettaByteFood</title>
    <link rel="icon" href="${ctx}/assets/img/favicon.svg" type="image/svg+xml">
    <link rel="stylesheet" href="${ctx}/assets/css/app.css">
    <c:if test="${not empty refresh}"><meta http-equiv="refresh" content="${refresh}"></c:if>
    <c:if test="${fn:contains(scripts, 'leaflet')}"><link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"></c:if>
</head>
<body class="area-${area}">
<a class="skip-link" href="#main">Skip to content</a>
<header class="topbar">
    <div class="topbar-inner">
        <a class="brand" href="${ctx}/${area == 'customer' ? 'customer/dashboard' : area == 'shop' ? 'shop/dashboard' : area == 'driver' ? 'driver/dashboard' : 'admin/dashboard'}">
            <span class="brand-mark" aria-hidden="true">Q</span>QuettaByte<span class="brand-accent">Food</span>
            <c:if test="${area != 'customer'}"><span class="brand-area">
                <c:choose><c:when test="${area == 'shop'}">Shop owner</c:when><c:when test="${area == 'driver'}">Driver</c:when><c:otherwise>Admin</c:otherwise></c:choose>
            </span></c:if>
        </a>
        <button class="nav-toggle" type="button" id="navToggle" aria-expanded="false" aria-controls="mainNav" aria-label="Menu">
            <span></span><span></span><span></span>
        </button>
        <nav class="main-nav" id="mainNav" aria-label="Main">
            <c:choose>
                <c:when test="${area == 'customer'}">
                    <a href="${ctx}/customer/dashboard" class="${nav == 'home' ? 'active' : ''}">Home</a>
                    <a href="${ctx}/customer/shops" class="${nav == 'shops' ? 'active' : ''}">Shops</a>
                    <a href="${ctx}/customer/orders" class="${nav == 'orders' ? 'active' : ''}">My orders</a>
                    <a href="${ctx}/customer/addresses" class="${nav == 'addresses' ? 'active' : ''}">Addresses</a>
                    <a href="${ctx}/customer/cart" class="nav-cart ${nav == 'cart' ? 'active' : ''}">Cart
                        <c:if test="${cartCount > 0}"><span class="badge-count">${cartCount}</span></c:if></a>
                </c:when>
                <c:when test="${area == 'shop'}">
                    <a href="${ctx}/shop/dashboard" class="${nav == 'home' ? 'active' : ''}">My shop</a>
                    <a href="${ctx}/shop/profile" class="${nav == 'profile' ? 'active' : ''}">My profile</a>
                </c:when>
                <c:when test="${area == 'driver'}">
                    <a href="${ctx}/driver/dashboard" class="${nav == 'home' ? 'active' : ''}">Deliveries</a>
                </c:when>
                <c:when test="${area == 'admin'}">
                    <a href="${ctx}/admin/dashboard" class="${nav == 'home' ? 'active' : ''}">Overview</a>
                    <a href="${ctx}/admin/orders" class="${nav == 'orders' ? 'active' : ''}">Orders</a>
                    <a href="${ctx}/admin/shops" class="${nav == 'shops' ? 'active' : ''}">Shops</a>
                    <a href="${ctx}/admin/users" class="${nav == 'users' ? 'active' : ''}">People</a>
                </c:when>
            </c:choose>
            <c:if test="${area != 'admin'}">
                <a href="${ctx}/messages" class="nav-icon nav-icon-first ${nav == 'messages' ? 'active' : ''}" title="Messages">&#128172;<span class="nav-icon-label"> Messages</span></a>
                <a href="${ctx}/notifications" class="nav-icon ${nav == 'notifications' ? 'active' : ''}" title="Notifications" id="notifLink" data-url="${ctx}/notifications?count=1">&#128276;<span class="nav-icon-label"> Alerts</span>
                    <span class="badge-count" id="notifBadge" ${unreadCount > 0 ? '' : 'hidden'}>${unreadCount}</span></a>
            </c:if>
            <div class="nav-user">
                <span class="avatar" aria-hidden="true">${qbf:initial(sessionScope.fullName)}</span>
                <span class="nav-user-name"><c:out value="${sessionScope.fullName}" /></span>
                <form action="${ctx}/logout" method="post">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <button type="submit" class="btn btn-ghost btn-sm">Sign out</button>
                </form>
            </div>
        </nav>
    </div>
</header>
<main id="main" class="page ${wide == 'true' ? 'page-wide' : ''}">
    <c:if test="${not empty flashMessage}">
        <div class="alert alert-${flashType == 'error' ? 'error' : 'success'}" role="${flashType == 'error' ? 'alert' : 'status'}">
            <c:out value="${flashMessage}" />
        </div>
    </c:if>
    <jsp:doBody />
</main>
<footer class="site-footer">
    <div>&copy; 2026 QuettaByteFood</div>
</footer>
<script src="${ctx}/assets/js/app.js"></script>
<c:if test="${fn:contains(scripts, 'leaflet')}"><script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script></c:if>
<c:if test="${fn:contains(scripts, 'route') or fn:contains(scripts, 'location')}"><script src="${ctx}/assets/js/geo.js"></script></c:if>
<c:if test="${fn:contains(scripts, 'route')}"><script src="${ctx}/assets/js/delivery-route.js"></script></c:if>
<c:if test="${fn:contains(scripts, 'location')}"><script src="${ctx}/assets/js/location-map.js"></script></c:if>
</body>
</html>
