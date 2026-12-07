package com.fooddelivery.dao;

import com.fooddelivery.dao.MessageDAO.OrderParticipants;
import com.fooddelivery.util.DBConnection;
import com.fooddelivery.util.SchemaSetup;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-app notifications for customers, shop owners and drivers.
 * The "event" methods never throw: a notification problem must never break an order.
 */
public class NotificationDAO {

    private static final Logger LOG = Logger.getLogger(NotificationDAO.class.getName());

    public static class Notification {
        private long notificationId;
        private String message;
        private String link;
        private boolean read;
        private Timestamp createdAt;

        public long getNotificationId() { return notificationId; }
        public void setNotificationId(long notificationId) { this.notificationId = notificationId; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getLink() { return link; }
        public void setLink(String link) { this.link = link; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
        public Timestamp getCreatedAt() { return createdAt; }
        public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    }

    // ------------------------------------------------------------------
    // Reading and marking
    // ------------------------------------------------------------------

    public List<Notification> list(long userId, int limit) throws SQLException {
        SchemaSetup.ensureNotifications();
        List<Notification> items = new ArrayList<Notification>();
        String sql = "SELECT NOTIFICATION_ID, MESSAGE, LINK, IS_READ, CREATED_AT FROM APP.NOTIFICATIONS "
                + "WHERE USER_ID = ? ORDER BY NOTIFICATION_ID DESC FETCH FIRST " + limit + " ROWS ONLY";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getLong("NOTIFICATION_ID"));
                    n.setMessage(rs.getString("MESSAGE"));
                    n.setLink(rs.getString("LINK"));
                    n.setRead(rs.getBoolean("IS_READ"));
                    n.setCreatedAt(rs.getTimestamp("CREATED_AT"));
                    items.add(n);
                }
            }
        }
        return items;
    }

    /** Unread count for the header badge. Returns 0 on any problem. */
    public static int countUnread(long userId) {
        try {
            SchemaSetup.ensureNotifications();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT COUNT(*) FROM APP.NOTIFICATIONS WHERE USER_ID = ? AND IS_READ = FALSE")) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.FINE, "Could not count notifications", e);
            return 0;
        }
    }

    /** Marks one notification read and returns its link (null if not found or not yours). */
    public String open(long userId, long notificationId) throws SQLException {
        SchemaSetup.ensureNotifications();
        try (Connection con = DBConnection.getConnection()) {
            String link = null;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT LINK FROM APP.NOTIFICATIONS WHERE NOTIFICATION_ID = ? AND USER_ID = ?")) {
                ps.setLong(1, notificationId);
                ps.setLong(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    link = rs.getString(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE APP.NOTIFICATIONS SET IS_READ = TRUE WHERE NOTIFICATION_ID = ? AND USER_ID = ?")) {
                ps.setLong(1, notificationId);
                ps.setLong(2, userId);
                ps.executeUpdate();
            }
            return link == null ? "" : link;
        }
    }

    public void markAllRead(long userId) throws SQLException {
        SchemaSetup.ensureNotifications();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE APP.NOTIFICATIONS SET IS_READ = TRUE WHERE USER_ID = ? AND IS_READ = FALSE")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    /** Marks notifications that point at the given link as read (used when a chat is opened). */
    public void markLinkRead(long userId, String link) {
        try {
            SchemaSetup.ensureNotifications();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "UPDATE APP.NOTIFICATIONS SET IS_READ = TRUE "
                         + "WHERE USER_ID = ? AND LINK = ? AND IS_READ = FALSE")) {
                ps.setLong(1, userId);
                ps.setString(2, link);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            LOG.log(Level.FINE, "Could not mark notifications read", e);
        }
    }

    // ------------------------------------------------------------------
    // Events (best effort, never throw)
    // ------------------------------------------------------------------

    public static void orderPlaced(long orderId, Timestamp scheduledFor) {
        try {
            OrderParticipants p = new MessageDAO().findParticipants(orderId);
            if (p != null && p.getOwnerId() != null) {
                send(p.getOwnerId(), "New order #" + orderId + " from " + p.getCustomerName()
                        + (scheduledFor == null ? "" : " for drop-off at "
                                + com.fooddelivery.util.ViewFn.dateTime(scheduledFor))
                        + ". Please accept it.", "/shop/dashboard");
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Notification failed (order placed)", e);
        }
    }

    /** actorRole is CUSTOMER, SHOP_OWNER, DRIVER or ADMIN: the person who caused the change. */
    public static void statusChanged(long orderId, String status, String actorRole) {
        try {
            OrderParticipants p = new MessageDAO().findParticipants(orderId);
            if (p == null) {
                return;
            }
            String shop = p.getShopName();
            String orderLink = "/customer/orders?orderId=" + orderId;
            if ("CONFIRMED".equals(status)) {
                send(p.getCustomerId(), shop + " accepted your order #" + orderId + ".", orderLink);
                if (p.getDriverId() != null) {
                    send(p.getDriverId(), "Order #" + orderId + " was accepted by " + shop + ".", "/driver/dashboard");
                } else {
                    broadcastToDrivers("Order #" + orderId + " at " + shop + " needs a driver.", "/driver/dashboard");
                }
            } else if ("PREPARING".equals(status)) {
                send(p.getCustomerId(), shop + " is preparing your order #" + orderId + ".", orderLink);
                if (p.getDriverId() != null) {
                    send(p.getDriverId(), "Order #" + orderId + " is being prepared. Head to " + shop + ".", "/driver/dashboard");
                }
            } else if ("OUT_FOR_DELIVERY".equals(status)) {
                send(p.getCustomerId(), "Your order #" + orderId + " is on its way!", orderLink);
                if (p.getOwnerId() != null) {
                    send(p.getOwnerId(), "Order #" + orderId + " was picked up by the driver.", "/shop/dashboard");
                }
            } else if ("DELIVERED".equals(status)) {
                send(p.getCustomerId(), "Order #" + orderId + " was delivered. Enjoy your meal!", orderLink);
                if (p.getOwnerId() != null) {
                    send(p.getOwnerId(), "Order #" + orderId + " was delivered to the customer.", "/shop/dashboard");
                }
            } else if ("CANCELLED".equals(status)) {
                if (!"CUSTOMER".equals(actorRole)) {
                    send(p.getCustomerId(), "Order #" + orderId + " from " + shop + " was cancelled.", orderLink);
                }
                if (!"SHOP_OWNER".equals(actorRole) && p.getOwnerId() != null) {
                    send(p.getOwnerId(), "Order #" + orderId + " was cancelled.", "/shop/dashboard");
                }
                if (p.getDriverId() != null) {
                    send(p.getDriverId(), "Order #" + orderId + " was cancelled. You no longer need to deliver it.", "/driver/dashboard");
                }
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Notification failed (status change)", e);
        }
    }

    public static void driverClaimed(long orderId) {
        try {
            OrderParticipants p = new MessageDAO().findParticipants(orderId);
            if (p == null || p.getDriverId() == null) {
                return;
            }
            send(p.getCustomerId(), p.getDriverName() + " will deliver your order #" + orderId + ".",
                    "/customer/orders?orderId=" + orderId);
            if (p.getOwnerId() != null) {
                send(p.getOwnerId(), p.getDriverName() + " will collect order #" + orderId + ".", "/shop/dashboard");
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Notification failed (driver claimed)", e);
        }
    }

    public static void messagePosted(long orderId, long senderId, String senderName, String body) {
        try {
            OrderParticipants p = new MessageDAO().findParticipants(orderId);
            if (p == null) {
                return;
            }
            String preview = body.length() > 80 ? body.substring(0, 77) + "..." : body;
            String text = senderName + " (order #" + orderId + "): " + preview;
            String link = "/messages?orderId=" + orderId;
            if (p.getCustomerId() != senderId) {
                send(p.getCustomerId(), text, link);
            }
            if (p.getOwnerId() != null && p.getOwnerId() != senderId) {
                send(p.getOwnerId(), text, link);
            }
            if (p.getDriverId() != null && p.getDriverId() != senderId) {
                send(p.getDriverId(), text, link);
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Notification failed (message)", e);
        }
    }

    // ------------------------------------------------------------------

    private static void broadcastToDrivers(String message, String link) throws SQLException {
        List<Long> drivers = new ArrayList<Long>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT USER_ID FROM APP.USERS WHERE ROLE = 'DRIVER'");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                drivers.add(rs.getLong(1));
            }
        }
        for (Long id : drivers) {
            send(id, message, link);
        }
    }

    private static void send(long userId, String message, String link) throws SQLException {
        SchemaSetup.ensureNotifications();
        String text = message.length() > 500 ? message.substring(0, 497) + "..." : message;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO APP.NOTIFICATIONS (USER_ID, MESSAGE, LINK) VALUES (?, ?, ?)")) {
            ps.setLong(1, userId);
            ps.setString(2, text);
            ps.setString(3, link);
            ps.executeUpdate();
        }
    }
}
