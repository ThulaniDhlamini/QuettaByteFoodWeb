package com.fooddelivery.dao;

import com.fooddelivery.util.DBConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DriverDeliveryDAO {

    private static volatile boolean assignmentTableChecked = false;

    public List<Delivery> getAvailableDeliveries() throws SQLException {
        return getDeliveries(
                "WHERE A.ORDER_ID IS NULL "
                + "AND O.ORDER_STATUS IN ('PENDING', 'CONFIRMED', 'PREPARING')",
                0);
    }

    public List<Delivery> getDeliveriesForDriver(long driverId) throws SQLException {
        return getDeliveries(
                "WHERE A.DRIVER_ID = ? "
                + "AND O.ORDER_STATUS IN ('PENDING', 'CONFIRMED', 'PREPARING', 'OUT_FOR_DELIVERY')",
                driverId);
    }

    private List<Delivery> getDeliveries(String condition, long driverId) throws SQLException {
        ensureAssignmentTable();
        boolean hasCoordinates = true;
        try {
            com.fooddelivery.util.SchemaSetup.ensureCoordinates();
        } catch (SQLException e) {
            hasCoordinates = false; // routes fall back to searching by address text
        }
        List<Delivery> deliveries = new ArrayList<Delivery>();
        String sql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.TOTAL_AMOUNT, S.SHOP_NAME, "
                + "S.STREET_ADDRESS AS PICKUP_STREET, S.SUBURB AS PICKUP_SUBURB, "
                + "S.CITY AS PICKUP_CITY, "
                + "AD.ADDRESS_LABEL, AD.STREET_ADDRESS AS DROP_STREET, "
                + "AD.SUBURB AS DROP_SUBURB, AD.CITY AS DROP_CITY, "
                + "AD.POSTAL_CODE, AD.DELIVERY_INSTRUCTIONS, "
                + "U.FULL_NAME AS CUSTOMER_NAME, U.PHONE AS CUSTOMER_PHONE"
                + (com.fooddelivery.util.SchemaSetup.scheduleAvailable() ? ", O.SCHEDULED_FOR" : "")
                + (hasCoordinates ? ", S.LATITUDE AS PICKUP_LAT, S.LONGITUDE AS PICKUP_LNG, "
                        + "AD.LATITUDE AS DROP_LAT, AD.LONGITUDE AS DROP_LNG " : " ")
                + "FROM APP.ORDERS O "
                + "INNER JOIN APP.SHOPS S ON O.SHOP_ID = S.SHOP_ID "
                + "INNER JOIN APP.ADDRESSES AD ON O.ADDRESS_ID = AD.ADDRESS_ID "
                + "INNER JOIN APP.USERS U ON O.CUSTOMER_ID = U.USER_ID "
                + "LEFT JOIN APP.DRIVER_ASSIGNMENTS A ON O.ORDER_ID = A.ORDER_ID "
                + condition + " ORDER BY O.CREATED_AT, O.ORDER_ID";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (driverId != 0) {
                statement.setLong(1, driverId);
            }
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    Delivery delivery = new Delivery();
                    delivery.setOrderId(results.getLong("ORDER_ID"));
                    delivery.setOrderStatus(results.getString("ORDER_STATUS"));
                    delivery.setTotalAmount(results.getBigDecimal("TOTAL_AMOUNT"));
                    delivery.setShopName(results.getString("SHOP_NAME"));
                    delivery.setPickupStreet(results.getString("PICKUP_STREET"));
                    delivery.setPickupSuburb(results.getString("PICKUP_SUBURB"));
                    delivery.setPickupCity(results.getString("PICKUP_CITY"));
                    delivery.setAddressLabel(results.getString("ADDRESS_LABEL"));
                    delivery.setDropStreet(results.getString("DROP_STREET"));
                    delivery.setDropSuburb(results.getString("DROP_SUBURB"));
                    delivery.setDropCity(results.getString("DROP_CITY"));
                    delivery.setPostalCode(results.getString("POSTAL_CODE"));
                    delivery.setDeliveryInstructions(results.getString("DELIVERY_INSTRUCTIONS"));
                    delivery.setCustomerName(results.getString("CUSTOMER_NAME"));
                    delivery.setCustomerPhone(results.getString("CUSTOMER_PHONE"));
                    if (com.fooddelivery.util.SchemaSetup.scheduleAvailable()) {
                        delivery.setScheduledFor(results.getTimestamp("SCHEDULED_FOR"));
                    }
                    if (hasCoordinates) {
                        delivery.setPickupLat(readDouble(results, "PICKUP_LAT"));
                        delivery.setPickupLng(readDouble(results, "PICKUP_LNG"));
                        delivery.setDropLat(readDouble(results, "DROP_LAT"));
                        delivery.setDropLng(readDouble(results, "DROP_LNG"));
                    }
                    deliveries.add(delivery);
                }
            }
        }
        return deliveries;
    }

    private static Double readDouble(ResultSet results, String column) throws SQLException {
        double value = results.getDouble(column);
        return results.wasNull() ? null : value;
    }

    public boolean claimDelivery(long orderId, long driverId) throws SQLException {
        ensureAssignmentTable();
        String sql = "INSERT INTO APP.DRIVER_ASSIGNMENTS (ORDER_ID, DRIVER_ID) "
                + "SELECT O.ORDER_ID, ? FROM APP.ORDERS O "
                + "WHERE O.ORDER_ID = ? "
                + "AND O.ORDER_STATUS IN ('PENDING', 'CONFIRMED', 'PREPARING') "
                + "AND NOT EXISTS (SELECT 1 FROM APP.DRIVER_ASSIGNMENTS A "
                + "WHERE A.ORDER_ID = O.ORDER_ID)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, driverId);
            statement.setLong(2, orderId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                return false; // someone else claimed it first
            }
            throw e;
        }
    }

    /**
     * Driver progress on one of their own deliveries:
     * "pickup"  moves CONFIRMED/PREPARING to OUT_FOR_DELIVERY,
     * "deliver" moves OUT_FOR_DELIVERY to DELIVERED.
     * Returns false if the order is not theirs or is in the wrong state.
     */
    public boolean updateProgress(long orderId, long driverId, String step) throws SQLException {
        ensureAssignmentTable();
        String newStatus;
        String allowedFrom;
        if ("pickup".equals(step)) {
            newStatus = "OUT_FOR_DELIVERY";
            allowedFrom = "('CONFIRMED', 'PREPARING')";
        } else if ("deliver".equals(step)) {
            newStatus = "DELIVERED";
            allowedFrom = "('OUT_FOR_DELIVERY')";
        } else {
            return false;
        }
        com.fooddelivery.util.SchemaSetup.ensureOrderStatuses();
        String sql = "UPDATE APP.ORDERS SET ORDER_STATUS = ? WHERE ORDER_ID = ? "
                + "AND ORDER_STATUS IN " + allowedFrom + " "
                + "AND ORDER_ID IN (SELECT ORDER_ID FROM APP.DRIVER_ASSIGNMENTS WHERE DRIVER_ID = ?)";
        boolean updated;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newStatus);
            statement.setLong(2, orderId);
            statement.setLong(3, driverId);
            updated = statement.executeUpdate() == 1;
        }
        if (updated && "DELIVERED".equals(newStatus)) {
            markCashPaymentCollected(orderId);
        }
        return updated;
    }

    /**
     * Best effort: once a cash-on-delivery order is delivered, mark its payment PAID.
     * The status change above is already committed, and the allowed PAYMENT_STATUS
     * values are defined by the database, so a failure here is logged, not thrown.
     */
    private void markCashPaymentCollected(long orderId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE APP.PAYMENTS SET PAYMENT_STATUS = 'PAID' "
                     + "WHERE ORDER_ID = ? AND PAYMENT_STATUS = 'PENDING'")) {
            statement.setLong(1, orderId);
            statement.executeUpdate();
        } catch (SQLException e) {
            Logger.getLogger(DriverDeliveryDAO.class.getName()).log(Level.WARNING,
                    "Could not mark payment as paid for order " + orderId, e);
        }
    }

    /** Creates the assignment table on first use if the SQL script was never run. */
    public void ensureAssignmentTable() throws SQLException {
        if (assignmentTableChecked) {
            return;
        }
        String sql = "CREATE TABLE APP.DRIVER_ASSIGNMENTS ("
                + "ORDER_ID BIGINT NOT NULL, "
                + "DRIVER_ID BIGINT NOT NULL, "
                + "ASSIGNED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "CONSTRAINT PK_DRIVER_ASSIGNMENTS PRIMARY KEY (ORDER_ID), "
                + "CONSTRAINT FK_DRIVER_ASSIGNMENT_ORDER FOREIGN KEY "
                + "(ORDER_ID) REFERENCES APP.ORDERS (ORDER_ID), "
                + "CONSTRAINT FK_DRIVER_ASSIGNMENT_DRIVER FOREIGN KEY "
                + "(DRIVER_ID) REFERENCES APP.USERS (USER_ID))";
        try (Connection connection = DBConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            if (!"X0Y32".equals(e.getSQLState())) {
                throw e;
            }
        }
        assignmentTableChecked = true;
    }

    public static class Delivery {
        private long orderId;
        private String orderStatus;
        private BigDecimal totalAmount;
        private String shopName;
        private String pickupStreet;
        private String pickupSuburb;
        private String pickupCity;
        private String addressLabel;
        private String dropStreet;
        private String dropSuburb;
        private String dropCity;
        private String postalCode;
        private String deliveryInstructions;
        private String customerName;
        private String customerPhone;
        private java.sql.Timestamp scheduledFor;
        public java.sql.Timestamp getScheduledFor() { return scheduledFor; }
        public void setScheduledFor(java.sql.Timestamp v) { this.scheduledFor = v; }
        private Double pickupLat;
        private Double pickupLng;
        private Double dropLat;
        private Double dropLng;

        public Double getPickupLat() { return pickupLat; }
        public void setPickupLat(Double v) { this.pickupLat = v; }
        public Double getPickupLng() { return pickupLng; }
        public void setPickupLng(Double v) { this.pickupLng = v; }
        public Double getDropLat() { return dropLat; }
        public void setDropLat(Double v) { this.dropLat = v; }
        public Double getDropLng() { return dropLng; }
        public void setDropLng(Double v) { this.dropLng = v; }

        public long getOrderId() { return orderId; }
        public void setOrderId(long orderId) { this.orderId = orderId; }
        public String getOrderStatus() { return orderStatus; }
        public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public String getShopName() { return shopName; }
        public void setShopName(String shopName) { this.shopName = shopName; }
        public String getPickupStreet() { return pickupStreet; }
        public void setPickupStreet(String pickupStreet) { this.pickupStreet = pickupStreet; }
        public String getPickupSuburb() { return pickupSuburb; }
        public void setPickupSuburb(String pickupSuburb) { this.pickupSuburb = pickupSuburb; }
        public String getPickupCity() { return pickupCity; }
        public void setPickupCity(String pickupCity) { this.pickupCity = pickupCity; }
        public String getAddressLabel() { return addressLabel; }
        public void setAddressLabel(String addressLabel) { this.addressLabel = addressLabel; }
        public String getDropStreet() { return dropStreet; }
        public void setDropStreet(String dropStreet) { this.dropStreet = dropStreet; }
        public String getDropSuburb() { return dropSuburb; }
        public void setDropSuburb(String dropSuburb) { this.dropSuburb = dropSuburb; }
        public String getDropCity() { return dropCity; }
        public void setDropCity(String dropCity) { this.dropCity = dropCity; }
        public String getPostalCode() { return postalCode; }
        public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
        public String getDeliveryInstructions() { return deliveryInstructions; }
        public void setDeliveryInstructions(String deliveryInstructions) {
            this.deliveryInstructions = deliveryInstructions;
        }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getCustomerPhone() { return customerPhone; }
        public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

        /** "street, suburb, city" with empty parts left out; used for map lookups. */
        public String getPickupAddress() {
            return join(pickupStreet, pickupSuburb, pickupCity);
        }

        public String getDropAddress() {
            return join(dropStreet, dropSuburb, dropCity, postalCode);
        }

        private static String join(String... parts) {
            StringBuilder sb = new StringBuilder();
            for (String part : parts) {
                if (part != null && !part.trim().isEmpty()) {
                    if (sb.length() > 0) {
                        sb.append(", ");
                    }
                    sb.append(part.trim());
                }
            }
            return sb.toString();
        }
    }
}
