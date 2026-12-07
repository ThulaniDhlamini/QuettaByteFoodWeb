<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="${shop.shopName}" area="customer" nav="shops">
    <div class="breadcrumb"><a href="${ctx}/customer/shops">&larr; All shops</a></div>
    <div class="page-head">
        <div><h1><c:out value="${shop.shopName}" /></h1>
            <p class="muted"><c:out value="${shop.description}" /></p>
            <p class="muted small">&#128205; <c:out value="${qbf:address(shop.streetAddress, shop.suburb, shop.city)}" /></p></div>
        <c:if test="${cartCount > 0}"><a class="btn btn-orange" href="${ctx}/customer/cart">View cart (${cartCount})</a></c:if>
    </div>
    <c:choose>
        <c:when test="${empty products}">
            <div class="card empty"><div class="big">&#127860;</div><h2>Nothing on the menu right now</h2><p>This shop has no items in stock. Try another shop.</p></div>
        </c:when>
        <c:otherwise>
            <div class="grid grid-auto">
                <c:forEach var="p" items="${products}">
                    <article class="card product">
                        <div class="thumb">
                            <c:choose>
                                <c:when test="${not empty qbf:safeImage(p.imageUrl)}"><img src="<c:out value='${qbf:safeImage(p.imageUrl)}' />" alt="<c:out value='${p.productName}' />" loading="lazy" referrerpolicy="no-referrer"></c:when>
                                <c:otherwise><span aria-hidden="true">&#127869;</span></c:otherwise>
                            </c:choose>
                        </div>
                        <h3><c:out value="${p.productName}" /></h3>
                        <p class="desc"><c:out value="${p.description}" /></p>
                        <div class="row row-between"><span class="price">${qbf:money(p.price)}</span>
                            <span class="muted small"><c:choose><c:when test="${p.stockQuantity <= 5}">Only ${p.stockQuantity} left</c:when><c:otherwise>In stock</c:otherwise></c:choose></span></div>
                        <form action="${ctx}/customer/cart/add" method="post">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="productId" value="${p.productId}">
                            <input type="hidden" name="shopId" value="${shop.shopId}">
                            <input type="number" name="quantity" value="1" min="1" max="${p.stockQuantity}" required aria-label="Quantity of ${fn:escapeXml(p.productName)}">
                            <button class="btn" type="submit" style="flex:1">Add to cart</button>
                        </form>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
