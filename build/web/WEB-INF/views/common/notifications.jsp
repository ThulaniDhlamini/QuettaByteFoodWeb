<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Notifications" area="${area}" nav="notifications">
    <div class="page-head">
        <div><h1>Notifications</h1><p class="muted">Updates about your orders and messages.</p></div>
        <c:if test="${unreadCount > 0}">
            <form method="post" action="${ctx}/notifications">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <button class="btn btn-outline btn-sm" type="submit">Mark all as read</button>
            </form>
        </c:if>
    </div>
    <c:if test="${not empty error}"><div class="alert alert-error" role="alert"><c:out value="${error}" /></div></c:if>
    <c:choose>
        <c:when test="${empty items}">
            <div class="card empty"><div class="big">&#128276;</div><h2>You are all caught up</h2><p>New order updates and messages will show up here.</p></div>
        </c:when>
        <c:otherwise>
            <section class="card" style="padding:6px 22px">
                <c:forEach var="n" items="${items}">
                    <a class="notif ${n.read ? '' : 'unread'}" href="${ctx}/notifications?open=${n.notificationId}">
                        <span class="dot" aria-hidden="true"></span>
                        <span class="notif-body"><span class="notif-text"><c:out value="${n.message}" /></span>
                            <span class="muted small">${qbf:dateTime(n.createdAt)}<c:if test="${not n.read}"> &middot; New</c:if></span></span>
                    </a>
                </c:forEach>
            </section>
        </c:otherwise>
    </c:choose>
</t:layout>
