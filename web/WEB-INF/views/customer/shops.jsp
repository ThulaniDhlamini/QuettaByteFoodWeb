<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Shops" area="customer" nav="shops">
    <div class="page-head">
        <div><h1>Discover shops</h1><p class="muted">Pick a shop, choose your meal and we will bring it to you.</p></div>
        <form class="search-bar" method="get" action="${ctx}/customer/shops" role="search">
            <input type="search" name="q" placeholder="Search shops or areas" aria-label="Search shops" value="<c:out value='${query}' />">
            <button class="btn" type="submit" data-keep>Search</button>
        </form>
    </div>
    <c:choose>
        <c:when test="${not empty error}"><div class="alert alert-error" role="alert"><c:out value="${error}" /></div></c:when>
        <c:when test="${empty shops}">
            <div class="card empty"><div class="big">&#127869;</div>
                <c:choose>
                    <c:when test="${not empty query}"><h2>No shops match &ldquo;<c:out value="${query}" />&rdquo;</h2><p><a href="${ctx}/customer/shops">Show all shops</a></p></c:when>
                    <c:otherwise><h2>No shops are open right now</h2><p>Please check again a little later.</p></c:otherwise>
                </c:choose>
            </div>
        </c:when>
        <c:otherwise>
            <div class="grid grid-auto">
                <c:forEach var="shop" items="${shops}">
                    <article class="card shop-card">
                        <div class="thumb" aria-hidden="true">&#127869;</div>
                        <h2><c:out value="${shop.shopName}" /></h2>
                        <p><c:choose><c:when test="${not empty shop.description}"><c:out value="${shop.description}" /></c:when><c:otherwise>Fresh meals made to order.</c:otherwise></c:choose></p>
                        <p class="small">&#128205; <c:out value="${qbf:address(shop.streetAddress, shop.suburb, shop.city)}" /></p>
                        <a class="btn" href="${ctx}/customer/menu?shopId=${shop.shopId}">View menu</a>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
