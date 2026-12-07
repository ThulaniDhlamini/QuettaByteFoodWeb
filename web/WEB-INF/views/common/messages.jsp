<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Messages" area="${area}" nav="messages">
    <div class="page-head"><div><h1>Messages</h1><p class="muted">Each order has one chat shared by the customer, the shop and the driver.</p></div></div>
    <c:choose>
        <c:when test="${empty conversations}">
            <div class="card empty"><div class="big">&#128172;</div><h2>No conversations yet</h2><p>When an order is placed you can chat about it here.</p></div>
        </c:when>
        <c:otherwise>
            <section class="card" style="padding:6px 22px">
                <c:forEach var="c" items="${conversations}">
                    <a class="line" href="${ctx}/messages?orderId=${c.orderId}" style="text-decoration:none;color:inherit">
                        <div class="line-main">
                            <strong>Order #${c.orderId} &middot; <c:out value="${c.shopName}" /></strong>
                            <span class="muted small">
                                <c:choose>
                                    <c:when test="${not empty c.lastBody}"><c:out value="${c.lastSender}" />: <c:out value="${c.lastBody}" /></c:when>
                                    <c:otherwise>No messages yet. Say hello.</c:otherwise>
                                </c:choose>
                            </span>
                        </div>
                        <div class="right"><span class="badge badge-${qbf:statusClass(c.status)}">${qbf:statusLabel(c.status)}</span><br>
                            <span class="muted small">${qbf:dateTime(c.lastAt)}</span></div>
                    </a>
                </c:forEach>
            </section>
        </c:otherwise>
    </c:choose>
</t:layout>
