package com.fooddelivery.controller;

import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.dao.OrderDAO;
import com.fooddelivery.dao.ProductDAO;
import com.fooddelivery.dao.ShopOwnerDAO;
import com.fooddelivery.dao.ShopOwnerDAO.OwnedShop;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/shop/dashboard")
public class ShopOwnerDashboardServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ShopOwnerDashboardServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            long ownerId = ownerId(request);
            List<OwnedShop> shops = new ShopOwnerDAO().getShopsForOwner(ownerId);
            ProductDAO productDAO = new ProductDAO();
            request.setAttribute("shops", shops);
            request.setAttribute("products", productDAO.getProductsByOwner(ownerId));
            request.setAttribute("categories", productDAO.getCategories());
            request.setAttribute("orders", new OrderDAO().getOrdersForShopOwner(ownerId));
            request.getRequestDispatcher("/WEB-INF/views/shop/shop-dashboard.jsp")
                    .forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load shop owner dashboard.", e);
        }
    }

    /** action = saveAddress (default), addProduct, updateProduct or orderStatus. */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        try {
            long ownerId = ownerId(request);
            if ("addProduct".equals(action)) {
                addProduct(request, ownerId);
            } else if ("updateProduct".equals(action)) {
                updateProduct(request, ownerId);
            } else if ("orderStatus".equals(action)) {
                updateOrder(request, ownerId);
            } else if ("saveShop".equals(action)) {
                saveShop(request, ownerId);
            } else if ("toggleOpen".equals(action)) {
                toggleOpen(request, ownerId);
            } else if ("editProduct".equals(action)) {
                editProduct(request, ownerId);
            } else if ("deleteProduct".equals(action)) {
                deleteProduct(request, ownerId);
            } else {
                saveAddress(request, ownerId);
            }
        } catch (SQLException e) {
            // Keep the page usable and make the cause traceable instead of showing a 500.
            LOG.log(Level.SEVERE, "Shop dashboard action '" + action + "' failed (SQLState "
                    + e.getSQLState() + ")", e);
            Flash.error(request, "That change could not be saved because of a database problem"
                    + " (code " + e.getSQLState() + "). Please try again, and tell the administrator if it keeps happening.");
        }
        response.sendRedirect(request.getContextPath() + "/shop/dashboard");
    }

    private void saveAddress(HttpServletRequest request, long ownerId) throws SQLException {
        String shopIdText = request.getParameter("shopId");
        String street = trim(request.getParameter("streetAddress"));
        String suburb = trim(request.getParameter("suburb"));
        String city = trim(request.getParameter("city"));
        if (shopIdText == null || !shopIdText.matches("[1-9][0-9]{0,9}")
                || street == null || street.isEmpty() || street.length() > 255
                || city == null || city.isEmpty() || city.length() > 100
                || (suburb != null && suburb.length() > 100)) {
            Flash.error(request, "Enter a valid street address and city.");
            return;
        }
        boolean updated = new ShopOwnerDAO().updateAddress(ownerId, Integer.parseInt(shopIdText),
                street, suburb == null || suburb.isEmpty() ? null : suburb, city);
        if (updated) {
            Flash.success(request, "Pickup address saved. New orders will use this location.");
        } else {
            Flash.error(request, "That shop is not assigned to your account.");
        }
    }

    private void addProduct(HttpServletRequest request, long ownerId) throws SQLException {
        String name = trim(request.getParameter("productName"));
        String description = trim(request.getParameter("description"));
        String imageUrl = trim(request.getParameter("imageUrl"));
        try {
            int shopId = Integer.parseInt(request.getParameter("shopId"));
            int categoryId = Integer.parseInt(request.getParameter("categoryId"));
            int stock = Integer.parseInt(request.getParameter("stockQuantity"));
            BigDecimal price = new BigDecimal(trim(request.getParameter("price")));

            if (name == null || name.isEmpty() || name.length() > 120
                    || (description != null && description.length() > 1000)
                    || (imageUrl != null && !imageUrl.isEmpty()
                            && (imageUrl.length() > 1000 || !imageUrl.startsWith("https://")))) {
                Flash.error(request, "Enter an item name (up to 120 characters) and, if you add an image, a link starting with https://.");
                return;
            }
            if (shopId <= 0 || categoryId <= 0 || stock < 0 || stock > 100000
                    || price.signum() <= 0 || price.scale() > 2 || price.compareTo(new BigDecimal("100000")) > 0) {
                Flash.error(request, "Price must be positive (up to 2 decimals) and stock cannot be negative.");
                return;
            }
            boolean added = new ProductDAO().addProductForOwner(ownerId, shopId, categoryId, name,
                    description == null || description.isEmpty() ? null : description, price,
                    imageUrl == null || imageUrl.isEmpty() ? null : imageUrl, stock);
            if (added) {
                Flash.success(request, name + " was added to your menu.");
            } else {
                Flash.error(request, "That shop is not assigned to your account.");
            }
        } catch (NumberFormatException e) {
            Flash.error(request, "Please enter valid numbers for category, price and stock.");
        }
    }

    private void updateProduct(HttpServletRequest request, long ownerId) throws SQLException {
        try {
            int productId = Integer.parseInt(request.getParameter("productId"));
            int stock = Integer.parseInt(request.getParameter("stockQuantity"));
            BigDecimal price = new BigDecimal(trim(request.getParameter("price")));
            boolean available = "true".equals(request.getParameter("available"));
            if (productId <= 0 || stock < 0 || stock > 100000 || price.signum() <= 0
                    || price.scale() > 2 || price.compareTo(new BigDecimal("100000")) > 0) {
                Flash.error(request, "Price must be positive (up to 2 decimals) and stock cannot be negative.");
                return;
            }
            if (new ProductDAO().updateProductForOwner(ownerId, productId, price, stock, available)) {
                Flash.success(request, "Menu item updated.");
            } else {
                Flash.error(request, "That item does not belong to your shop.");
            }
        } catch (NumberFormatException e) {
            Flash.error(request, "Please enter valid numbers for price and stock.");
        }
    }

    private void saveShop(HttpServletRequest request, long ownerId) throws SQLException {
        String idText = request.getParameter("shopId");
        String name = trim(request.getParameter("shopName"));
        String description = trim(request.getParameter("description"));
        String street = trim(request.getParameter("streetAddress"));
        String suburb = trim(request.getParameter("suburb"));
        String city = trim(request.getParameter("city"));
        if (idText == null || !idText.matches("[1-9][0-9]{0,9}") || name == null || name.isEmpty()
                || name.length() > 120 || (description != null && description.length() > 500)
                || street == null || street.isEmpty() || street.length() > 255
                || city == null || city.isEmpty() || city.length() > 100
                || (suburb != null && suburb.length() > 100)) {
            Flash.error(request, "Enter a shop name, a street address and a city (check the lengths).");
            return;
        }
        boolean saved = new ShopOwnerDAO().updateShopDetails(ownerId, Integer.parseInt(idText), name,
                description == null || description.isEmpty() ? null : description, street,
                suburb == null || suburb.isEmpty() ? null : suburb, city);
        if (saved) {
            new ShopOwnerDAO().updateShopCoordinates(ownerId, Integer.parseInt(idText),
                    CustomerAddressServlet.parseCoordinate(request.getParameter("latitude"), 90),
                    CustomerAddressServlet.parseCoordinate(request.getParameter("longitude"), 180));
            Flash.success(request, "Shop details saved.");
        } else {
            Flash.error(request, "That shop is not assigned to your account.");
        }
    }

    private void toggleOpen(HttpServletRequest request, long ownerId) throws SQLException {
        String idText = request.getParameter("shopId");
        if (idText == null || !idText.matches("[1-9][0-9]{0,9}")) {
            Flash.error(request, "Invalid shop.");
            return;
        }
        boolean open = "true".equals(request.getParameter("open"));
        if (new ShopOwnerDAO().setOpen(ownerId, Integer.parseInt(idText), open)) {
            Flash.success(request, open ? "Your shop is open. Customers can order now."
                    : "Your shop is closed. Customers cannot order until you open it again.");
        } else {
            Flash.error(request, open ? "Only approved shops can be opened. Ask an admin to approve it."
                    : "That shop is not assigned to your account.");
        }
    }

    private void editProduct(HttpServletRequest request, long ownerId) throws SQLException {
        try {
            int productId = Integer.parseInt(request.getParameter("productId"));
            String name = trim(request.getParameter("productName"));
            String description = trim(request.getParameter("description"));
            String imageUrl = trim(request.getParameter("imageUrl"));
            if (name == null || name.isEmpty() || name.length() > 120
                    || (description != null && description.length() > 1000)
                    || (imageUrl != null && !imageUrl.isEmpty()
                            && (imageUrl.length() > 1000 || !imageUrl.startsWith("https://")))) {
                Flash.error(request, "Enter an item name and, if you add a photo, a link starting with https://.");
                return;
            }
            boolean saved = new ProductDAO().updateProductDetailsForOwner(ownerId, productId, name,
                    description == null || description.isEmpty() ? null : description,
                    imageUrl == null || imageUrl.isEmpty() ? null : imageUrl);
            if (saved) {
                Flash.success(request, "Item details saved.");
            } else {
                Flash.error(request, "That item does not belong to your shop.");
            }
        } catch (NumberFormatException e) {
            Flash.error(request, "Invalid item.");
        }
    }

    private void deleteProduct(HttpServletRequest request, long ownerId) throws SQLException {
        try {
            int result = new ProductDAO().deleteProductForOwner(ownerId,
                    Integer.parseInt(request.getParameter("productId")));
            if (result == ProductDAO.REMOVED) {
                Flash.success(request, "Item removed from your menu.");
            } else if (result == ProductDAO.HIDDEN_INSTEAD) {
                Flash.success(request, "This item is on past orders, so it was hidden from the menu instead of deleted.");
            } else {
                Flash.error(request, "That item does not belong to your shop.");
            }
        } catch (NumberFormatException e) {
            Flash.error(request, "Invalid item.");
        }
    }

    private void updateOrder(HttpServletRequest request, long ownerId) throws SQLException {
        try {
            long orderId = Long.parseLong(request.getParameter("orderId"));
            String status = request.getParameter("status");
            if (new OrderDAO().updateStatusForShopOwner(orderId, ownerId, status)) {
                NotificationDAO.statusChanged(orderId, status, "SHOP_OWNER");
                Flash.success(request, "Order #" + orderId + " updated.");
            } else {
                Flash.error(request, "Order #" + orderId + " cannot be changed to that status right now.");
            }
        } catch (NumberFormatException e) {
            Flash.error(request, "Invalid order number.");
        }
    }

    private long ownerId(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("userId")).longValue();
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
