package com.fooddelivery.controller;

import com.fooddelivery.dao.DriverDeliveryDAO;
import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/driver/dashboard")
public class DriverDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            long driverId = ((Number) request.getSession().getAttribute("userId")).longValue();
            DriverDeliveryDAO dao = new DriverDeliveryDAO();
            request.setAttribute("deliveries", dao.getDeliveriesForDriver(driverId));
            request.setAttribute("availableDeliveries", dao.getAvailableDeliveries());
        } catch (SQLException e) {
            throw new ServletException("Unable to load driver deliveries.", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/driver/driver-dashboard.jsp")
                .forward(request, response);
    }

    /** action = claim (default), pickup or deliver. */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            long driverId = ((Number) request.getSession().getAttribute("userId")).longValue();
            long orderId = Long.parseLong(request.getParameter("orderId"));
            String action = request.getParameter("action");
            DriverDeliveryDAO dao = new DriverDeliveryDAO();

            if ("pickup".equals(action) || "deliver".equals(action)) {
                if (dao.updateProgress(orderId, driverId, action)) {
                    NotificationDAO.statusChanged(orderId,
                            "pickup".equals(action) ? "OUT_FOR_DELIVERY" : "DELIVERED", "DRIVER");
                    Flash.success(request, "pickup".equals(action)
                            ? "Order #" + orderId + " is out for delivery."
                            : "Order #" + orderId + " marked as delivered. Nice work!");
                } else {
                    Flash.error(request, "That step is not available for order #" + orderId
                            + " right now. If the shop has not accepted it yet, wait for it to be confirmed.");
                }
            } else {
                if (dao.claimDelivery(orderId, driverId)) {
                    NotificationDAO.driverClaimed(orderId);
                    Flash.success(request, "Order #" + orderId + " is now yours.");
                } else {
                    Flash.error(request, "Order #" + orderId + " was already claimed or is no longer available.");
                }
            }
            response.sendRedirect(request.getContextPath() + "/driver/dashboard");
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
        } catch (SQLException e) {
            Logger.getLogger(DriverDashboardServlet.class.getName()).log(Level.SEVERE,
                    "Driver action failed (SQLState " + e.getSQLState() + ")", e);
            Flash.error(request, "That change could not be saved because of a database problem (code "
                    + e.getSQLState() + "). Please try again.");
            response.sendRedirect(request.getContextPath() + "/driver/dashboard");
        }
    }
}
