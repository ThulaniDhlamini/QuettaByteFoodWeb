<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="qbf" uri="http://quettabyte.food/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Shops" area="admin" nav="shops" wide="true">
    <div class="page-head"><div><h1>Shops</h1><p class="muted">Approve new shops, choose their owner and decide whether they are taking orders.</p></div></div>
    <div class="table-wrap">
        <table>
            <thead><tr><th>Shop</th><th>Pickup address</th><th>Owner</th><th>Approval</th><th>Orders</th><th></th></tr></thead>
            <tbody>
            <c:if test="${empty shops}"><tr><td colspan="6" class="empty">No shops found.</td></tr></c:if>
            <c:forEach var="s" items="${shops}">
                <tr>
                    <td><strong><c:out value="${s.shopName}" /></strong><div class="muted small"><c:out value="${s.description}" /></div></td>
                    <td class="small"><c:out value="${qbf:address(s.streetAddress, s.suburb, s.city)}" /></td>
                    <td>
                        <form class="inline-form" method="post" action="${ctx}/admin/shops">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="shopId" value="${s.shopId}">
                            <select name="ownerId" aria-label="Owner of ${fn:escapeXml(s.shopName)}">
                                <option value="">Unassigned</option>
                                <c:forEach var="owner" items="${shopOwners}">
                                    <option value="${owner.userId}" ${s.shopOwnerId == owner.userId ? 'selected' : ''}><c:out value="${owner.fullName}" /> (<c:out value="${owner.email}" />)</option>
                                </c:forEach>
                            </select>
                            <button class="btn btn-outline btn-sm" type="submit">Save</button>
                        </form>
                    </td>
                    <td><span class="badge ${s.approved ? 'badge-approved' : 'badge-pending'}"><c:out value="${qbf:statusLabel(s.approvalStatus)}" /></span></td>
                    <td><span class="badge ${s.isOpen ? 'badge-open' : 'badge-closed'}">${s.isOpen ? 'Open' : 'Closed'}</span></td>
                    <td>
                        <c:choose>
                            <c:when test="${not s.approved}">
                                <form method="post" action="${ctx}/admin/shops"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="shopId" value="${s.shopId}"><input type="hidden" name="action" value="approve"><button class="btn btn-sm" type="submit">Approve</button></form>
                            </c:when>
                            <c:otherwise>
                                <form method="post" action="${ctx}/admin/shops"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="shopId" value="${s.shopId}"><input type="hidden" name="isOpen" value="${not s.isOpen}"><button class="btn btn-outline btn-sm" type="submit">${s.isOpen ? 'Close shop' : 'Open shop'}</button></form>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</t:layout>
