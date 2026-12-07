package com.fooddelivery.controller;

import com.fooddelivery.dao.ShopOwnerDAO;
import com.fooddelivery.util.DBConnection;
import com.fooddelivery.util.Flash;
import java.io.IOException;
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

@WebServlet("/admin/shops")
public class AdminShopsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Map<String, Object>> shops = new ArrayList<Map<String, Object>>();
        ShopOwnerDAO shopOwnerDAO = new ShopOwnerDAO();
        try {
            shopOwnerDAO.ensureOwnerColumn();
            request.setAttribute("shopOwners", shopOwnerDAO.getShopOwners());
        } catch (SQLException e) {
            throw new ServletException("Unable to load shop owners.", e);
        }
        String sql = "SELECT SHOP_ID, SHOP_NAME, DESCRIPTION, STREET_ADDRESS, SUBURB, CITY, "
                + "IS_OPEN, APPROVAL_STATUS, SHOP_OWNER_ID FROM APP.SHOPS ORDER BY SHOP_NAME, SHOP_ID";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                Map<String, Object> shop = new HashMap<String, Object>();
                shop.put("shopId", results.getInt("SHOP_ID"));
                shop.put("shopName", results.getString("SHOP_NAME"));
                shop.put("description", results.getString("DESCRIPTION"));
                shop.put("streetAddress", results.getString("STREET_ADDRESS"));
                shop.put("suburb", results.getString("SUBURB"));
                shop.put("city", results.getString("CITY"));
                shop.put("isOpen", results.getBoolean("IS_OPEN"));
                shop.put("approvalStatus", results.getString("APPROVAL_STATUS"));
                shop.put("approved", "APPROVED".equalsIgnoreCase(results.getString("APPROVAL_STATUS")));
                long ownerId = results.getLong("SHOP_OWNER_ID");
                shop.put("shopOwnerId", results.wasNull() ? null : ownerId);
                shops.add(shop);
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to load shops.", e);
        }
        request.setAttribute("shops", shops);
        request.getRequestDispatcher("/WEB-INF/views/admin/admin-shops.jsp").forward(request, response);
    }

    /** action = owner (assign owner), approve, or open/close via isOpen. */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String back = request.getContextPath() + "/admin/shops";
        String shopIdText = request.getParameter("shopId");
        if (shopIdText == null || !shopIdText.matches("[1-9][0-9]{0,9}")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid shop.");
            return;
        }
        int shopId = Integer.parseInt(shopIdText);
        String action = request.getParameter("action");
        try {
            if ("approve".equals(action)) {
                try (Connection connection = DBConnection.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE APP.SHOPS SET APPROVAL_STATUS = 'APPROVED' WHERE SHOP_ID = ?")) {
                    statement.setInt(1, shopId);
                    if (statement.executeUpdate() == 1) {
                        Flash.success(request, "Shop approved. You can now open it for orders.");
                    } else {
                        Flash.error(request, "Shop not found.");
                    }
                }
            } else if (request.getParameter("ownerId") != null) {
                String ownerIdText = request.getParameter("ownerId");
                if (!ownerIdText.isEmpty() && !ownerIdText.matches("[1-9][0-9]{0,18}")) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid owner.");
                    return;
                }
                try {
                    new ShopOwnerDAO().assignOwner(shopId,
                            ownerIdText.isEmpty() ? null : Long.valueOf(ownerIdText));
                    Flash.success(request, "Shop owner updated.");
                } catch (SQLException e) {
                    // assignOwner uses SQLException for "not a shop owner" / "shop not found"
                    if (e.getSQLState() == null) {
                        Flash.error(request, e.getMessage());
                    } else {
                        throw e;
                    }
                }
            } else {
                String openText = request.getParameter("isOpen");
                if (!"true".equals(openText) && !"false".equals(openText)) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid status.");
                    return;
                }
                boolean open = Boolean.parseBoolean(openText);
                String sql = open
                        ? "UPDATE APP.SHOPS SET IS_OPEN = TRUE WHERE SHOP_ID = ? AND APPROVAL_STATUS = 'APPROVED'"
                        : "UPDATE APP.SHOPS SET IS_OPEN = FALSE WHERE SHOP_ID = ?";
                try (Connection connection = DBConnection.getConnection();
                     PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setInt(1, shopId);
                    if (statement.executeUpdate() == 1) {
                        Flash.success(request, open ? "Shop is now open for orders." : "Shop is now closed.");
                    } else {
                        Flash.error(request, open ? "Only approved shops can be opened." : "Shop not found.");
                    }
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to update shop.", e);
        }
        response.sendRedirect(back);
    }
}
