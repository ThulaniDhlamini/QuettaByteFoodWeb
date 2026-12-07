package com.fooddelivery.controller;

import com.fooddelivery.dao.AddressDAO;
import com.fooddelivery.dao.OrderDAO;
import com.fooddelivery.model.Address;
import com.fooddelivery.util.CartItem;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/customer/checkout")
public class CheckoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        @SuppressWarnings("unchecked")
        Map<Integer, CartItem> cart = (Map<Integer, CartItem>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/customer/cart");
            return;
        }
        try {
            long userId = ((Number) session.getAttribute("userId")).longValue();
            List<Address> addresses = new AddressDAO().getAddressesByUser(userId);

            BigDecimal subtotal = BigDecimal.ZERO;
            for (CartItem item : cart.values()) {
                subtotal = subtotal.add(item.getSubtotal());
            }
            Object selected = session.getAttribute("selectedCheckoutAddressId");
            if (selected != null) {
                session.removeAttribute("selectedCheckoutAddressId");
            } else if (!addresses.isEmpty()) {
                selected = addresses.get(0).getAddressId();
            }

            // Earliest drop-off: 2 hours from now plus a 15 minute grace for filling in the page.
            java.time.LocalDateTime earliest = java.time.LocalDateTime.now().plusHours(2).plusMinutes(15)
                    .withSecond(0).withNano(0);
            int minute = earliest.getMinute();
            earliest = earliest.plusMinutes((5 - minute % 5) % 5);
            java.time.format.DateTimeFormatter picker =
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
            request.setAttribute("minSchedule", earliest.format(picker));
            request.setAttribute("maxSchedule",
                    java.time.LocalDateTime.now().plusDays(14).withSecond(0).withNano(0).format(picker));

            request.setAttribute("cart", cart);
            request.setAttribute("addresses", addresses);
            request.setAttribute("selectedAddressId", selected == null ? "" : selected.toString());
            request.setAttribute("subtotal", subtotal);
            request.setAttribute("deliveryFee", OrderDAO.DELIVERY_FEE);
            request.setAttribute("total", subtotal.add(OrderDAO.DELIVERY_FEE));
            request.getRequestDispatcher("/WEB-INF/views/customer/checkout.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load checkout information.", e);
        }
    }
}
