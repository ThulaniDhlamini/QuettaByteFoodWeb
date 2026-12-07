package com.fooddelivery.controller;

import com.fooddelivery.dao.OrderDAO;
import com.fooddelivery.dao.OrderDAO.OrderSummary;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/customer/dashboard")
public class CustomerDashboardServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CustomerDashboardServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long customerId = ((Number) request.getSession().getAttribute("userId")).longValue();
        List<OrderSummary> recent = new ArrayList<OrderSummary>();
        try {
            List<OrderSummary> all = new OrderDAO().getOrdersByCustomer(customerId);
            recent = all.subList(0, Math.min(3, all.size()));
        } catch (SQLException e) {
            // The dashboard is still useful without the recent-orders panel.
            LOG.log(Level.WARNING, "Could not load recent orders", e);
        }
        request.setAttribute("recentOrders", recent);
        request.getRequestDispatcher("/WEB-INF/views/customer/dashboard.jsp")
                .forward(request, response);
    }
}
