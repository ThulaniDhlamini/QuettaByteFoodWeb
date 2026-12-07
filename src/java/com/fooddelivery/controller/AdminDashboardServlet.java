package com.fooddelivery.controller;

import com.fooddelivery.util.DBConnection;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/admin/dashboard")
public class AdminDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection connection = DBConnection.getConnection()) {
            request.setAttribute("totalOrders",
                    readCount(connection, "SELECT COUNT(*) FROM APP.ORDERS"));
            request.setAttribute("pendingOrders", readCount(connection,
                    "SELECT COUNT(*) FROM APP.ORDERS WHERE ORDER_STATUS = 'PENDING'"));
            request.setAttribute("activeOrders", readCount(connection,
                    "SELECT COUNT(*) FROM APP.ORDERS WHERE ORDER_STATUS IN "
                    + "('CONFIRMED', 'PREPARING', 'OUT_FOR_DELIVERY')"));
            request.setAttribute("totalCustomers", readCount(connection,
                    "SELECT COUNT(*) FROM APP.USERS WHERE ROLE = 'CUSTOMER'"));
            request.setAttribute("totalDrivers", readCount(connection,
                    "SELECT COUNT(*) FROM APP.USERS WHERE ROLE = 'DRIVER'"));
            request.setAttribute("totalShops",
                    readCount(connection, "SELECT COUNT(*) FROM APP.SHOPS"));
            request.setAttribute("pendingShops", readCount(connection,
                    "SELECT COUNT(*) FROM APP.SHOPS WHERE APPROVAL_STATUS <> 'APPROVED'"));
            request.setAttribute("revenue", readAmount(connection,
                    "SELECT SUM(TOTAL_AMOUNT) FROM APP.ORDERS WHERE ORDER_STATUS = 'DELIVERED'"));
            request.setAttribute("recentOrders", recentOrders(connection));
        } catch (SQLException e) {
            throw new ServletException("Unable to load admin dashboard metrics.", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/admin/admin-dashboard.jsp")
                .forward(request, response);
    }

    private long readCount(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getLong(1) : 0L;
        }
    }

    private BigDecimal readAmount(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            if (result.next()) {
                BigDecimal value = result.getBigDecimal(1);
                if (value != null) {
                    return value;
                }
            }
            return BigDecimal.ZERO;
        }
    }

    private List<Map<String, Object>> recentOrders(Connection connection) throws SQLException {
        List<Map<String, Object>> orders = new ArrayList<Map<String, Object>>();
        String sql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.TOTAL_AMOUNT, O.CREATED_AT, "
                + "U.FULL_NAME, S.SHOP_NAME FROM APP.ORDERS O "
                + "INNER JOIN APP.USERS U ON U.USER_ID = O.CUSTOMER_ID "
                + "INNER JOIN APP.SHOPS S ON S.SHOP_ID = O.SHOP_ID "
                + "ORDER BY O.CREATED_AT DESC, O.ORDER_ID DESC FETCH FIRST 6 ROWS ONLY";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> order = new HashMap<String, Object>();
                order.put("orderId", rs.getLong("ORDER_ID"));
                order.put("status", rs.getString("ORDER_STATUS"));
                order.put("total", rs.getBigDecimal("TOTAL_AMOUNT"));
                order.put("createdAt", rs.getTimestamp("CREATED_AT"));
                order.put("customerName", rs.getString("FULL_NAME"));
                order.put("shopName", rs.getString("SHOP_NAME"));
                orders.add(order);
            }
        }
        return orders;
    }
}
