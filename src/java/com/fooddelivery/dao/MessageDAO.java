package com.fooddelivery.dao;

import com.fooddelivery.util.DBConnection;
import com.fooddelivery.util.SchemaSetup;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-order conversations. Everyone involved in an order (the customer, the shop
 * owner and the assigned driver) shares one thread.
 */
public class MessageDAO {

    public static class OrderParticipants {
        private long orderId;
        private String status;
        private String shopName;
        private long customerId;
        private String customerName;
        private Long ownerId;
        private String ownerName;
        private Long driverId;
        private String driverName;

        public long getOrderId() { return orderId; }
        public void setOrderId(long orderId) { this.orderId = orderId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getShopName() { return shopName; }
        public void setShopName(String shopName) { this.shopName = shopName; }
        public long getCustomerId() { return customerId; }
        public void setCustomerId(long customerId) { this.customerId = customerId; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public Long getOwnerId() { return ownerId; }
        public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public Long getDriverId() { return driverId; }
        public void setDriverId(Long driverId) { this.driverId = driverId; }
        public String getDriverName() { return driverName; }
        public void setDriverName(String driverName) { this.driverName = driverName; }

        public boolean includes(long userId) {
            return customerId == userId
                    || (ownerId != null && ownerId == userId)
                    || (driverId != null && driverId == userId);
        }

        /** "Customer", "Shop" or "Driver" for a participant, empty for anyone else. */
        public String roleLabel(long userId) {
            if (customerId == userId) {
                return "Customer";
            }
            if (ownerId != null && ownerId == userId) {
                return "Shop";
            }
            if (driverId != null && driverId == userId) {
                return "Driver";
            }
            return "";
        }
    }

    public static class ChatMessage {
        private long messageId;
        private long senderId;
        private String senderName;
        private String senderRole;
        private String body;
        private Timestamp createdAt;

        public long getMessageId() { return messageId; }
        public void setMessageId(long messageId) { this.messageId = messageId; }
        public long getSenderId() { return senderId; }
        public void setSenderId(long senderId) { this.senderId = senderId; }
        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }
        public String getSenderRole() { return senderRole; }
        public void setSenderRole(String senderRole) { this.senderRole = senderRole; }
        public String getBody() { return body; }
        public void setBody(String body) { this.body = body; }
        public Timestamp getCreatedAt() { return createdAt; }
        public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    }

    public static class Conversation {
        private long orderId;
        private String status;
        private String shopName;
        private String lastBody;
        private String lastSender;
        private Timestamp lastAt;

        public long getOrderId() { return orderId; }
        public void setOrderId(long orderId) { this.orderId = orderId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getShopName() { return shopName; }
        public void setShopName(String shopName) { this.shopName = shopName; }
        public String getLastBody() { return lastBody; }
        public void setLastBody(String lastBody) { this.lastBody = lastBody; }
        public String getLastSender() { return lastSender; }
        public void setLastSender(String lastSender) { this.lastSender = lastSender; }
        public Timestamp getLastAt() { return lastAt; }
        public void setLastAt(Timestamp lastAt) { this.lastAt = lastAt; }
    }

    private static void prepare() throws SQLException {
        SchemaSetup.ensureMessages();
        new DriverDeliveryDAO().ensureAssignmentTable();
        new ShopOwnerDAO().ensureOwnerColumn();
    }

    /** Who is involved in an order, or null if the order does not exist. */
    public OrderParticipants findParticipants(long orderId) throws SQLException {
        prepare();
        String sql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.CUSTOMER_ID, C.FULL_NAME AS CNAME, "
                + "S.SHOP_NAME, S.SHOP_OWNER_ID, OW.FULL_NAME AS ONAME, A.DRIVER_ID, D.FULL_NAME AS DNAME "
                + "FROM APP.ORDERS O "
                + "INNER JOIN APP.USERS C ON C.USER_ID = O.CUSTOMER_ID "
                + "INNER JOIN APP.SHOPS S ON S.SHOP_ID = O.SHOP_ID "
                + "LEFT JOIN APP.USERS OW ON OW.USER_ID = S.SHOP_OWNER_ID "
                + "LEFT JOIN APP.DRIVER_ASSIGNMENTS A ON A.ORDER_ID = O.ORDER_ID "
                + "LEFT JOIN APP.USERS D ON D.USER_ID = A.DRIVER_ID "
                + "WHERE O.ORDER_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                OrderParticipants p = new OrderParticipants();
                p.setOrderId(rs.getLong("ORDER_ID"));
                p.setStatus(rs.getString("ORDER_STATUS"));
                p.setShopName(rs.getString("SHOP_NAME"));
                p.setCustomerId(rs.getLong("CUSTOMER_ID"));
                p.setCustomerName(rs.getString("CNAME"));
                long owner = rs.getLong("SHOP_OWNER_ID");
                if (!rs.wasNull()) {
                    p.setOwnerId(owner);
                    p.setOwnerName(rs.getString("ONAME"));
                }
                long driver = rs.getLong("DRIVER_ID");
                if (!rs.wasNull()) {
                    p.setDriverId(driver);
                    p.setDriverName(rs.getString("DNAME"));
                }
                return p;
            }
        }
    }

    public void post(long orderId, long senderId, String body) throws SQLException {
        SchemaSetup.ensureMessages();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO APP.MESSAGES (ORDER_ID, SENDER_ID, BODY) VALUES (?, ?, ?)")) {
            ps.setLong(1, orderId);
            ps.setLong(2, senderId);
            ps.setString(3, body);
            ps.executeUpdate();
        }
    }

    public List<ChatMessage> getThread(long orderId) throws SQLException {
        SchemaSetup.ensureMessages();
        List<ChatMessage> messages = new ArrayList<ChatMessage>();
        String sql = "SELECT M.MESSAGE_ID, M.SENDER_ID, U.FULL_NAME, U.ROLE, M.BODY, M.CREATED_AT "
                + "FROM APP.MESSAGES M INNER JOIN APP.USERS U ON U.USER_ID = M.SENDER_ID "
                + "WHERE M.ORDER_ID = ? ORDER BY M.MESSAGE_ID";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChatMessage m = new ChatMessage();
                    m.setMessageId(rs.getLong("MESSAGE_ID"));
                    m.setSenderId(rs.getLong("SENDER_ID"));
                    m.setSenderName(rs.getString("FULL_NAME"));
                    m.setSenderRole(rs.getString("ROLE"));
                    m.setBody(rs.getString("BODY"));
                    m.setCreatedAt(rs.getTimestamp("CREATED_AT"));
                    messages.add(m);
                }
            }
        }
        return messages;
    }

    /** The user's most recent orders (up to 50) with the latest message of each, if any. */
    public List<Conversation> getConversations(long userId) throws SQLException {
        prepare();
        Map<Long, Conversation> byOrder = new LinkedHashMap<Long, Conversation>();
        String sql = "SELECT O.ORDER_ID, O.ORDER_STATUS, S.SHOP_NAME, O.CREATED_AT "
                + "FROM APP.ORDERS O INNER JOIN APP.SHOPS S ON S.SHOP_ID = O.SHOP_ID "
                + "LEFT JOIN APP.DRIVER_ASSIGNMENTS A ON A.ORDER_ID = O.ORDER_ID "
                + "WHERE O.CUSTOMER_ID = ? OR S.SHOP_OWNER_ID = ? OR A.DRIVER_ID = ? "
                + "ORDER BY O.CREATED_AT DESC, O.ORDER_ID DESC FETCH FIRST 50 ROWS ONLY";
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setLong(1, userId);
                ps.setLong(2, userId);
                ps.setLong(3, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Conversation c = new Conversation();
                        c.setOrderId(rs.getLong("ORDER_ID"));
                        c.setStatus(rs.getString("ORDER_STATUS"));
                        c.setShopName(rs.getString("SHOP_NAME"));
                        c.setLastAt(rs.getTimestamp("CREATED_AT"));
                        byOrder.put(c.getOrderId(), c);
                    }
                }
            }
            if (byOrder.isEmpty()) {
                return new ArrayList<Conversation>();
            }
            StringBuilder marks = new StringBuilder();
            for (int i = 0; i < byOrder.size(); i++) {
                marks.append(i == 0 ? "?" : ", ?");
            }
            String lastSql = "SELECT M.ORDER_ID, M.BODY, M.CREATED_AT, U.FULL_NAME FROM APP.MESSAGES M "
                    + "INNER JOIN APP.USERS U ON U.USER_ID = M.SENDER_ID "
                    + "WHERE M.MESSAGE_ID IN (SELECT MAX(MESSAGE_ID) FROM APP.MESSAGES "
                    + "WHERE ORDER_ID IN (" + marks + ") GROUP BY ORDER_ID)";
            try (PreparedStatement ps = con.prepareStatement(lastSql)) {
                int i = 1;
                for (Long id : byOrder.keySet()) {
                    ps.setLong(i++, id);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Conversation c = byOrder.get(rs.getLong("ORDER_ID"));
                        if (c != null) {
                            c.setLastBody(rs.getString("BODY"));
                            c.setLastSender(rs.getString("FULL_NAME"));
                            c.setLastAt(rs.getTimestamp("CREATED_AT"));
                        }
                    }
                }
            }
        }
        return new ArrayList<Conversation>(byOrder.values());
    }
}
