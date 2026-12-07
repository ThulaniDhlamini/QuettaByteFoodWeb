package com.fooddelivery.controller;

import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.dao.OrderDAO;
import com.fooddelivery.dao.OrderDAO.OrderDetails;
import com.fooddelivery.util.CartItem;
import com.fooddelivery.util.Flash;
import com.fooddelivery.util.OrderException;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * POST places the order, then redirects to GET which shows the confirmation.
 * (Post/Redirect/Get: refreshing the confirmation page can never place a second order.)
 */
@WebServlet("/customer/place-order")
public class PlaceOrderServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(PlaceOrderServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String context = request.getContextPath();
        try {
            long customerId = ((Number) request.getSession().getAttribute("userId")).longValue();
            long orderId = Long.parseLong(request.getParameter("orderId"));
            OrderDetails order = new OrderDAO().getOrderDetailsByCustomer(orderId, customerId);
            if (order == null) {
                response.sendRedirect(context + "/customer/orders");
                return;
            }
            request.setAttribute("order", order);
            request.getRequestDispatcher("/WEB-INF/views/customer/order-confirmation.jsp")
                    .forward(request, response);
        } catch (NumberFormatException e) {
            response.sendRedirect(context + "/customer/orders");
        } catch (SQLException e) {
            throw new ServletException("Unable to load order confirmation.", e);
        }
    }

    /** Drop-off time must be at least 2 hours (and at most 14 days) from now; null if not. */
    private static Timestamp parseSchedule(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            LocalDateTime chosen = LocalDateTime.parse(text.trim());
            LocalDateTime now = LocalDateTime.now();
            if (chosen.isBefore(now.plusHours(2)) || chosen.isAfter(now.plusDays(14))) {
                return null;
            }
            return Timestamp.valueOf(chosen);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        String context = request.getContextPath();
        @SuppressWarnings("unchecked")
        Map<Integer, CartItem> cart = (Map<Integer, CartItem>) session.getAttribute("cart");

        // Double-click protection: the cart is already gone because the order just succeeded.
        Object lastOrder = session.getAttribute("lastOrderId");
        Object lastAt = session.getAttribute("lastOrderAt");
        if ((cart == null || cart.isEmpty()) && lastOrder != null && lastAt instanceof Long
                && System.currentTimeMillis() - (Long) lastAt < 15000) {
            response.sendRedirect(context + "/customer/place-order?orderId=" + lastOrder);
            return;
        }
        try {
            long customerId = ((Number) session.getAttribute("userId")).longValue();
            long addressId = Long.parseLong(request.getParameter("addressId"));
            Timestamp scheduled = null;
            if ("scheduled".equals(request.getParameter("deliveryOption"))) {
                scheduled = parseSchedule(request.getParameter("scheduledFor"));
                if (scheduled == null) {
                    Flash.error(request, "Please choose a drop-off time between 2 hours and 14 days from now.");
                    response.sendRedirect(context + "/customer/checkout");
                    return;
                }
            }
            long orderId = new OrderDAO().placeOrder(customerId, addressId, cart, scheduled);

            session.removeAttribute("cart"); // only after the transaction committed
            NotificationDAO.orderPlaced(orderId, scheduled);
            session.setAttribute("lastOrderId", orderId);
            session.setAttribute("lastOrderAt", System.currentTimeMillis());
            response.sendRedirect(context + "/customer/place-order?orderId=" + orderId);
        } catch (NumberFormatException e) {
            Flash.error(request, "Please choose a delivery address.");
            response.sendRedirect(context + "/customer/checkout");
        } catch (OrderException e) {
            Flash.error(request, e.getMessage());
            response.sendRedirect(context + "/customer/checkout");
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Order could not be placed", e);
            Flash.error(request, "We could not place your order because of a system problem. "
                    + "Nothing was charged. Please try again.");
            response.sendRedirect(context + "/customer/checkout");
        }
    }
}
