package com.fooddelivery.controller;

import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.dao.OrderDAO;
import com.fooddelivery.util.DBConnection;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/admin/orders")
public class AdminOrdersServlet extends HttpServlet {

    private static final List<String> STATUSES = Arrays.asList(
            "PENDING", "CONFIRMED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED");
    private static final int MAX_ROWS = 200;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String filter = request.getParameter("status");
        if (filter != null && !STATUSES.contains(filter)) {
            filter = null;
        }
        long selectedOrderId = 0;
        String selectedText = request.getParameter("orderId");
        if (selectedText != null && !selectedText.trim().isEmpty()) {
            try {
                selectedOrderId = Long.parseLong(selectedText.trim());
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
                return;
            }
        }

        List<Map<String, Object>> orders = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> orderItems = new ArrayList<Map<String, Object>>();
        String orderSql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.SUBTOTAL, O.DELIVERY_FEE, "
                + "O.TOTAL_AMOUNT, O.CREATED_AT, U.FULL_NAME, U.EMAIL, S.SHOP_NAME"
                + (com.fooddelivery.util.SchemaSetup.scheduleAvailable() ? ", O.SCHEDULED_FOR " : " ")
                + "FROM APP.ORDERS O "
                + "INNER JOIN APP.USERS U ON O.CUSTOMER_ID = U.USER_ID "
                + "INNER JOIN APP.SHOPS S ON O.SHOP_ID = S.SHOP_ID "
                + (filter == null ? "" : "WHERE O.ORDER_STATUS = ? ")
                + "ORDER BY O.CREATED_AT DESC, O.ORDER_ID DESC FETCH FIRST " + MAX_ROWS + " ROWS ONLY";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(orderSql)) {
                if (filter != null) {
                    ps.setString(1, filter);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> order = new HashMap<String, Object>();
                        order.put("orderId", rs.getLong("ORDER_ID"));
                        order.put("status", rs.getString("ORDER_STATUS"));
                        order.put("subtotal", rs.getBigDecimal("SUBTOTAL"));
                        order.put("deliveryFee", rs.getBigDecimal("DELIVERY_FEE"));
                        order.put("totalAmount", rs.getBigDecimal("TOTAL_AMOUNT"));
                        order.put("createdAt", rs.getTimestamp("CREATED_AT"));
                        order.put("customerName", rs.getString("FULL_NAME"));
                        order.put("customerEmail", rs.getString("EMAIL"));
                        order.put("shopName", rs.getString("SHOP_NAME"));
                        if (com.fooddelivery.util.SchemaSetup.scheduleAvailable()) {
                            order.put("scheduledFor", rs.getTimestamp("SCHEDULED_FOR"));
                        }
                        orders.add(order);
                    }
                }
            }
            if (selectedOrderId > 0) {
                try (PreparedStatement itemPs = conn.prepareStatement(
                        "SELECT PRODUCT_ID, PRODUCT_NAME, QUANTITY, UNIT_PRICE, LINE_TOTAL "
                        + "FROM APP.ORDER_ITEMS WHERE ORDER_ID = ? ORDER BY ORDER_ITEM_ID")) {
                    itemPs.setLong(1, selectedOrderId);
                    try (ResultSet rs = itemPs.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> item = new HashMap<String, Object>();
                            item.put("productId", rs.getLong("PRODUCT_ID"));
                            item.put("productName", rs.getString("PRODUCT_NAME"));
                            item.put("quantity", rs.getInt("QUANTITY"));
                            item.put("unitPrice", rs.getBigDecimal("UNIT_PRICE"));
                            item.put("lineTotal", rs.getBigDecimal("LINE_TOTAL"));
                            orderItems.add(item);
                        }
                    }
                }
                request.setAttribute("selectedOrderId", selectedOrderId);
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to load orders.", e);
        }
        request.setAttribute("orders", orders);
        request.setAttribute("orderItems", orderItems);
        request.setAttribute("statusFilter", filter == null ? "" : filter);
        request.setAttribute("maxRows", MAX_ROWS);
        request.getRequestDispatcher("/WEB-INF/views/admin/admin-orders.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String back = request.getContextPath() + "/admin/orders";
        long orderId;
        try {
            orderId = Long.parseLong(request.getParameter("orderId"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
            return;
        }
        try {
            if ("delete".equals(request.getParameter("action"))) {
                if (deleteOrder(orderId)) {
                    Flash.success(request, "Order #" + orderId + " and its records were deleted.");
                } else {
                    Flash.error(request, "Order #" + orderId + " was not found.");
                }
            } else {
                String newStatus = request.getParameter("status");
                if (newStatus == null || !STATUSES.contains(newStatus)) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order status.");
                    return;
                }
                int result = new OrderDAO().updateStatusByAdmin(orderId, newStatus);
                if (result == OrderDAO.STATUS_UPDATED) {
                    NotificationDAO.statusChanged(orderId, newStatus, "ADMIN");
                    Flash.success(request, "Order #" + orderId + " is now "
                            + newStatus.toLowerCase().replace('_', ' ') + ".");
                } else if (result == OrderDAO.STATUS_LOCKED) {
                    Flash.error(request, "Order #" + orderId
                            + " was cancelled, so it cannot be reopened. Ask the customer to place a new order.");
                } else {
                    Flash.error(request, "Order #" + orderId + " was not found.");
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to update the order.", e);
        }
        String filter = request.getParameter("filter");
        response.sendRedirect(filter != null && STATUSES.contains(filter) ? back + "?status=" + filter : back);
    }

    private boolean deleteOrder(long orderId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement assignment = connection.prepareStatement(
                        "DELETE FROM APP.DRIVER_ASSIGNMENTS WHERE ORDER_ID = ?")) {
                    assignment.setLong(1, orderId);
                    assignment.executeUpdate();
                } catch (SQLException e) {
                    if (!"42X05".equals(e.getSQLState())) { // table not created yet
                        throw e;
                    }
                }
                try (PreparedStatement messages = connection.prepareStatement(
                        "DELETE FROM APP.MESSAGES WHERE ORDER_ID = ?")) {
                    messages.setLong(1, orderId);
                    messages.executeUpdate();
                } catch (SQLException e) {
                    if (!"42X05".equals(e.getSQLState())) { // messages table not created yet
                        throw e;
                    }
                }
                for (String table : new String[]{"PAYMENTS", "ORDER_ITEMS"}) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "DELETE FROM APP." + table + " WHERE ORDER_ID = ?")) {
                        statement.setLong(1, orderId);
                        statement.executeUpdate();
                    }
                }
                boolean deleted;
                try (PreparedStatement orderStatement = connection.prepareStatement(
                        "DELETE FROM APP.ORDERS WHERE ORDER_ID = ?")) {
                    orderStatement.setLong(1, orderId);
                    deleted = orderStatement.executeUpdate() == 1;
                }
                if (deleted) {
                    connection.commit();
                } else {
                    connection.rollback();
                }
                return deleted;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
