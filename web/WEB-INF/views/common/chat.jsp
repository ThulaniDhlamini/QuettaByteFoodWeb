<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Order #${participants.orderId} chat" area="${area}" nav="messages">
    <div class="breadcrumb"><a href="${ctx}/messages">&larr; All messages</a></div>
    <div class="page-head">
        <div><h1>Order #${participants.orderId}</h1>
            <p class="muted"><c:out value="${participants.shopName}" /> &middot; <span class="badge badge-${qbf:statusClass(participants.status)}">${qbf:statusLabel(participants.status)}</span></p></div>
    </div>
    <section class="card chat">
        <div class="chat-people small">
            <span><strong>Customer:</strong> <c:out value="${participants.customerName}" /></span>
            <span><strong>Shop:</strong> <c:out value="${empty participants.ownerName ? participants.shopName : participants.ownerName}" /></span>
            <span><strong>Driver:</strong> <c:choose><c:when test="${not empty participants.driverName}"><c:out value="${participants.driverName}" /></c:when><c:otherwise><em>not assigned yet</em></c:otherwise></c:choose></span>
        </div>
        <div id="thread" class="thread" aria-live="polite">
            <c:if test="${empty thread}"><p class="muted center" style="text-align:center;margin:30px 0">No messages yet. Write the first one below.</p></c:if>
            <c:forEach var="m" items="${thread}">
                <div class="msg ${m.senderId == me ? 'mine' : 'theirs'}">
                    <div class="msg-meta"><strong><c:out value="${m.senderName}" /></strong> <span>${qbf:statusLabel(m.senderRole)}</span></div>
                    <div class="msg-body"><c:out value="${m.body}" /></div>
                    <div class="msg-time">${qbf:dateTime(m.createdAt)}</div>
                </div>
            </c:forEach>
            <div id="end"></div>
        </div>
        <form class="chat-form" method="post" action="${ctx}/messages">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="orderId" value="${participants.orderId}">
            <label for="body" class="sr-only">Your message</label>
            <textarea id="body" name="body" rows="2" maxlength="1000" required placeholder="Write a message..." data-submit-on-enter></textarea>
            <button class="btn" type="submit">Send</button>
        </form>
    </section>
</t:layout>
