package com.fooddelivery.controller;

import com.fooddelivery.dao.ProductDAO;
import com.fooddelivery.model.Product;
import com.fooddelivery.util.CartItem;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/customer/cart/add")
public class AddToCartServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AddToCartServlet.class.getName());
    private static final int MAX_PER_ITEM = 50;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String context = request.getContextPath();
        HttpSession session = request.getSession();
        String back = context + "/customer/shops";
        try {
            int productId = Integer.parseInt(request.getParameter("productId"));
            int quantity = Integer.parseInt(request.getParameter("quantity"));
            if (productId <= 0 || quantity <= 0 || quantity > MAX_PER_ITEM) {
                Flash.error(request, "Please choose a quantity between 1 and " + MAX_PER_ITEM + ".");
                response.sendRedirect(returnTo(request, back));
                return;
            }
            Product product = new ProductDAO().getAvailableProduct(productId);
            if (product == null) {
                Flash.error(request, "Sorry, that item is no longer available.");
                response.sendRedirect(returnTo(request, back));
                return;
            }
            back = context + "/customer/menu?shopId=" + product.getShopId();

            @SuppressWarnings("unchecked")
            Map<Integer, CartItem> cart = (Map<Integer, CartItem>) session.getAttribute("cart");
            if (cart == null) {
                cart = new LinkedHashMap<Integer, CartItem>();
                session.setAttribute("cart", cart);
            }
            // One order = one shop. Block mixing and tell the customer what to do.
            for (CartItem other : cart.values()) {
                if (other.getProduct().getShopId() != product.getShopId()) {
                    Flash.error(request, "Your cart already has items from another shop. "
                            + "Check out or clear your cart before ordering from a different shop.");
                    response.sendRedirect(back);
                    return;
                }
            }
            CartItem existing = cart.get(productId);
            int currentQuantity = existing == null ? 0 : existing.getQuantity();
            if (quantity > product.getStockQuantity() - currentQuantity) {
                Flash.error(request, "Only " + product.getStockQuantity() + " of "
                        + product.getProductName() + " in stock"
                        + (currentQuantity > 0 ? " (you already have " + currentQuantity + " in your cart)" : "")
                        + ".");
                response.sendRedirect(back);
                return;
            }
            if (existing == null) {
                cart.put(productId, new CartItem(product, quantity));
            } else {
                existing.setQuantity(currentQuantity + quantity);
            }
            Flash.success(request, "Added " + quantity + " \u00d7 " + product.getProductName() + " to your cart.");
            response.sendRedirect(back);
        } catch (NumberFormatException e) {
            Flash.error(request, "Please check the item and quantity, then try again.");
            response.sendRedirect(back);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Unable to add product to cart", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "We could not add this item. Please try again.");
        }
    }

    /** Only same-site return paths are honoured. */
    private String returnTo(HttpServletRequest request, String fallback) {
        String shopId = request.getParameter("shopId");
        if (shopId != null && shopId.matches("[1-9][0-9]{0,9}")) {
            return request.getContextPath() + "/customer/menu?shopId=" + shopId;
        }
        return fallback;
    }
}
