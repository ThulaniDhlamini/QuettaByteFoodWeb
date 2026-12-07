package com.fooddelivery.controller;

import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.dao.NotificationDAO.Notification;
import com.fooddelivery.util.Roles;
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

/** Notification centre for customers, shop owners and drivers. */
@WebServlet("/notifications")
public class NotificationsServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(NotificationsServlet.class.getName());
    private final NotificationDAO dao = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long userId = userId(request);

        // Small endpoint the header badge polls: plain number of unread notifications.
        if ("1".equals(request.getParameter("count"))) {
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().print(NotificationDAO.countUnread(userId));
            return;
        }
        // Opening one notification marks it read and goes to where it points.
        String open = request.getParameter("open");
        if (open != null) {
            try {
                String link = dao.open(userId, Long.parseLong(open));
                response.sendRedirect(request.getContextPath() + safeLink(link));
            } catch (NumberFormatException e) {
                response.sendRedirect(request.getContextPath() + "/notifications");
            } catch (SQLException e) {
                LOG.log(Level.WARNING, "Could not open notification", e);
                response.sendRedirect(request.getContextPath() + "/notifications");
            }
            return;
        }
        List<Notification> items = new ArrayList<Notification>();
        try {
            items = dao.list(userId, 60);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not load notifications", e);
            request.setAttribute("error", "Notifications could not be loaded right now.");
        }
        request.setAttribute("items", items);
        request.setAttribute("area", areaFor((String) request.getSession().getAttribute("role")));
        request.getRequestDispatcher("/WEB-INF/views/common/notifications.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            dao.markAllRead(userId(request));
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not mark notifications read", e);
        }
        response.sendRedirect(request.getContextPath() + "/notifications");
    }

    /** Only same-site paths are followed. */
    private static String safeLink(String link) {
        if (link == null || link.isEmpty() || !link.startsWith("/") || link.startsWith("//")) {
            return "/notifications";
        }
        return link;
    }

    static String areaFor(String role) {
        if (Roles.SHOP_OWNER.equals(role)) {
            return "shop";
        }
        if (Roles.DRIVER.equals(role)) {
            return "driver";
        }
        if (Roles.ADMIN.equals(role)) {
            return "admin";
        }
        return "customer";
    }

    private static long userId(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("userId")).longValue();
    }
}
