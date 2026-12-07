package com.fooddelivery.controller;

import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.dao.OrderDAO;
import com.fooddelivery.dao.OrderDAO.OrderDetails;
import com.fooddelivery.dao.OrderDAO.OrderSummary;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/customer/orders")
public class CustomerOrdersServlet extends HttpServlet {

    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            long customerId = ((Number) request.getSession().getAttribute("userId")).longValue();
            String orderIdParameter = request.getParameter("orderId");

            if (orderIdParameter != null && !orderIdParameter.trim().isEmpty()) {
                OrderDetails order = orderDAO.getOrderDetailsByCustomer(
                        Long.parseLong(orderIdParameter.trim()), customerId);
                if (order == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Order not found.");
                    return;
                }
                request.setAttribute("order", order);
                request.getRequestDispatcher("/WEB-INF/views/customer/order-details.jsp")
                        .forward(request, response);
            } else {
                List<OrderSummary> orders = orderDAO.getOrdersByCustomer(customerId);
                request.setAttribute("orders", orders);
                request.getRequestDispatcher("/WEB-INF/views/customer/orders.jsp")
                        .forward(request, response);
            }
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
        } catch (SQLException e) {
            throw new ServletException("Unable to retrieve customer orders.", e);
        }
    }

    /** Customers can cancel an order while it is still pending. */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String context = request.getContextPath();
        try {
            long customerId = ((Number) request.getSession().getAttribute("userId")).longValue();
            long orderId = Long.parseLong(request.getParameter("orderId"));
            if (!"cancel".equals(request.getParameter("action"))) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            if (orderDAO.cancelOrderByCustomer(orderId, customerId)) {
                NotificationDAO.statusChanged(orderId, "CANCELLED", "CUSTOMER");
                Flash.success(request, "Order #" + orderId + " was cancelled.");
            } else {
                Flash.error(request, "This order can no longer be cancelled because the shop has already accepted it.");
            }
            response.sendRedirect(context + "/customer/orders?orderId=" + orderId);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
        } catch (SQLException e) {
            throw new ServletException("Unable to cancel the order.", e);
        }
    }
}
