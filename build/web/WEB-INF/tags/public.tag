<%@ tag description="Layout for login, register and error pages" pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="heading" required="false" %>
<%@ attribute name="subtitle" required="false" %>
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
</head>
<body class="auth-body">
<main class="auth-shell">
    <aside class="auth-art" aria-hidden="true">
        <a class="brand brand-light" href="${ctx}/"><span class="brand-mark">Q</span>QuettaByte<span class="brand-accent">Food</span></a>
        <div>
            <h2>Good food,<br>delivered fresh.</h2>
            <p>Order from local shops, track your delivery, pay when it arrives.</p>
        </div>
        <div class="auth-art-emoji">&#127858; &#127829; &#127828;</div>
    </aside>
    <section class="auth-panel">
        <a class="brand auth-brand-mobile" href="${ctx}/"><span class="brand-mark">Q</span>QuettaByte<span class="brand-accent">Food</span></a>
        <div class="auth-card">
            <c:if test="${not empty heading}"><h1><c:out value="${heading}" /></h1></c:if>
            <c:if test="${not empty subtitle}"><p class="muted auth-sub"><c:out value="${subtitle}" /></p></c:if>
            <jsp:doBody />
        </div>
    </section>
</main>
<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
