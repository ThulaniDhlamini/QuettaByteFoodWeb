package com.fooddelivery.controller;

import com.fooddelivery.dao.ProductDAO;
import com.fooddelivery.model.Product;
import com.fooddelivery.util.CartItem;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Iterator;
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

@WebServlet("/customer/cart")
public class CartServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CartServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Map<Integer, CartItem> cart = getCart(session);
        try {
            refreshFromDatabase(request, cart);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not refresh cart prices", e);
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.values()) {
            subtotal = subtotal.add(item.getSubtotal());
        }
        request.setAttribute("cart", cart);
        request.setAttribute("subtotal", subtotal);
        request.getRequestDispatcher("/WEB-INF/views/customer/cart.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String context = request.getContextPath();
        Map<Integer, CartItem> cart = getCart(request.getSession());
        String action = request.getParameter("action");
        try {
            if ("clear".equals(action)) {
                cart.clear();
                Flash.success(request, "Your cart is now empty.");
            } else if ("remove".equals(action)) {
                cart.remove(Integer.parseInt(request.getParameter("productId")));
            } else if ("update".equals(action)) {
                int productId = Integer.parseInt(request.getParameter("productId"));
                int quantity = Integer.parseInt(request.getParameter("quantity"));
                CartItem item = cart.get(productId);
                if (item != null) {
                    if (quantity <= 0) {
                        cart.remove(productId);
                    } else {
                        Product product = new ProductDAO().getAvailableProduct(productId);
                        if (product == null) {
                            cart.remove(productId);
                            Flash.error(request, "That item is no longer available and was removed.");
                        } else if (quantity > product.getStockQuantity()) {
                            Flash.error(request, "Only " + product.getStockQuantity()
                                    + " of " + product.getProductName() + " in stock.");
                        } else {
                            item.setQuantity(quantity);
                            item.getProduct().setPrice(product.getPrice());
                            item.getProduct().setStockQuantity(product.getStockQuantity());
                        }
                    }
                }
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            response.sendRedirect(context + "/customer/cart");
        } catch (NumberFormatException e) {
            Flash.error(request, "Please check the quantity and try again.");
            response.sendRedirect(context + "/customer/cart");
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Unable to update shopping cart", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "We could not update your cart. Please try again.");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<Integer, CartItem> getCart(HttpSession session) {
        Map<Integer, CartItem> cart = (Map<Integer, CartItem>) session.getAttribute("cart");
        if (cart == null) {
            cart = new LinkedHashMap<Integer, CartItem>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }

    /**
     * Keeps the cart honest: drops items that were removed or sold out, lowers
     * quantities to the stock left and refreshes prices, telling the customer.
     */
    private void refreshFromDatabase(HttpServletRequest request, Map<Integer, CartItem> cart)
            throws SQLException {
        ProductDAO productDAO = new ProductDAO();
        StringBuilder notes = new StringBuilder();
        Iterator<Map.Entry<Integer, CartItem>> iterator = cart.entrySet().iterator();
        while (iterator.hasNext()) {
            CartItem item = iterator.next().getValue();
            Product current = productDAO.getAvailableProduct(item.getProduct().getProductId());
            if (current == null) {
                notes.append(item.getProduct().getProductName()).append(" is no longer available and was removed. ");
                iterator.remove();
                continue;
            }
            if (item.getQuantity() > current.getStockQuantity()) {
                item.setQuantity(current.getStockQuantity());
                notes.append("Only ").append(current.getStockQuantity()).append(" of ")
                        .append(current.getProductName()).append(" left. ");
            }
            if (item.getProduct().getPrice().compareTo(current.getPrice()) != 0) {
                notes.append("The price of ").append(current.getProductName()).append(" changed. ");
            }
            item.getProduct().setPrice(current.getPrice());
            item.getProduct().setStockQuantity(current.getStockQuantity());
        }
        if (notes.length() > 0 && request.getAttribute(Flash.MESSAGE) == null) {
            request.setAttribute(Flash.TYPE, "error");
            request.setAttribute(Flash.MESSAGE, notes.toString().trim());
        }
    }
}
