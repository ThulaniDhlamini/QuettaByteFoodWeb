<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Delivery addresses" area="customer" nav="addresses" scripts="location">
    <c:if test="${returnTo == 'checkout'}"><div class="breadcrumb"><a href="${ctx}/customer/checkout">&larr; Back to checkout</a></div></c:if>
    <div class="page-head"><div><h1>Delivery addresses</h1><p class="muted">Save the places you want your food delivered.</p></div></div>
    <c:if test="${not empty error}"><div class="alert alert-error" role="alert"><c:out value="${error}" /></div></c:if>
    <div class="layout-split split-even">
        <section class="card">
            <h2>Add a new address</h2>
            <form method="post" action="${ctx}/customer/addresses">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="returnTo" value="<c:out value='${returnTo}' />">
                <input type="hidden" name="latitude" value="<c:out value='${param.latitude}' />">
                <input type="hidden" name="longitude" value="<c:out value='${param.longitude}' />">
                <div class="location-panel address-picker" data-country="za">
                    <label for="addressSearch" style="margin-top:0">Find your address</label>
                    <input id="addressSearch" class="js-address-search" type="search" autocomplete="off" placeholder="Start typing: street, suburb or city">
                    <ul class="search-results" hidden></ul>
                    <div class="row" style="margin-top:10px">
                        <button type="button" class="btn btn-outline btn-sm js-locate" data-keep>&#128205; Use my current location</button>
                    </div>
                    <p class="location-status" aria-live="polite">Pick a result and the fields below fill in for you. This also lets drivers find you on the map.</p>
                    <iframe class="location-map" title="Map showing the selected address" hidden loading="lazy" referrerpolicy="no-referrer"></iframe>
                </div>
                <div class="form-grid">
                    <div><label for="addressLabel">Label</label><input id="addressLabel" name="addressLabel" maxlength="50" placeholder="Home, Work..." value="<c:out value='${param.addressLabel}' />"></div>
                    <div><label for="postalCode">Postal code</label><input id="postalCode" name="postalCode" maxlength="15" value="<c:out value='${param.postalCode}' />"></div>
                    <div class="full"><label for="streetAddress">Street address *</label><input id="streetAddress" name="streetAddress" maxlength="255" required placeholder="House number and street" value="<c:out value='${param.streetAddress}' />"></div>
                    <div><label for="suburb">Suburb</label><input id="suburb" name="suburb" maxlength="100" value="<c:out value='${param.suburb}' />"></div>
                    <div><label for="city">City *</label><input id="city" name="city" maxlength="100" required value="<c:out value='${param.city}' />"></div>
                    <div class="full"><label for="deliveryInstructions">Delivery instructions</label><textarea id="deliveryInstructions" name="deliveryInstructions" rows="2" maxlength="500" placeholder="Gate code, landmark..."><c:out value='${param.deliveryInstructions}' /></textarea></div>
                </div>
                <button class="btn" style="margin-top:16px" type="submit">Save address</button>
            </form>
        </section>
        <section class="card" style="margin-top:0">
            <h2>Saved addresses</h2>
            <c:choose>
                <c:when test="${empty addresses}"><p class="muted">You have not saved an address yet.</p></c:when>
                <c:otherwise>
                    <c:forEach var="a" items="${addresses}">
                        <div class="line">
                            <div class="line-main"><strong><c:out value="${empty a.addressLabel ? 'Delivery address' : a.addressLabel}" /></strong>
                                <span class="muted small"><c:out value="${qbf:address(a.streetAddress, a.suburb, a.city)}" /> <c:out value="${a.postalCode}" /></span>
                                <c:if test="${not empty a.deliveryInstructions}"><span class="muted small">Note: <c:out value="${a.deliveryInstructions}" /></span></c:if></div>
                            <form action="${ctx}/customer/addresses" method="post" data-confirm="Delete this address?">
                                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="delete">
                                <input type="hidden" name="addressId" value="${a.addressId}">
                                <button class="btn btn-danger btn-sm" type="submit">Delete</button>
                            </form>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</t:layout>
