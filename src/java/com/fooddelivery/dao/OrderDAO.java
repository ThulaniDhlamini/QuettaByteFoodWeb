package com.fooddelivery.dao;

import com.fooddelivery.util.CartItem;
import com.fooddelivery.util.DBConnection;
import com.fooddelivery.util.OrderException;
import com.fooddelivery.util.SchemaSetup;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class OrderDAO {

    /** Flat delivery fee added to every order. Change it here; checkout reads the same value. */
    public static final BigDecimal DELIVERY_FEE = new BigDecimal("0.00");

    public static final int STATUS_UPDATED = 1;
    public static final int STATUS_NOT_FOUND = 0;
    public static final int STATUS_LOCKED = -1;

    // ------------------------------------------------------------------
    // View models
    // ------------------------------------------------------------------

    /** One order in a customer's order history. */
    public static class OrderSummary {
        private long orderId;
        private String orderStatus;
        private String shopName;
        private BigDecimal subtotal;
        private BigDecimal deliveryFee;
        private BigDecimal totalAmount;
        private Timestamp createdAt;
        private Timestamp scheduledFor;

        public Timestamp getScheduledFor() { return scheduledFor; }
        public void setScheduledFor(Timestamp scheduledFor) { this.scheduledFor = scheduledFor; }
        public long getOrderId() { return orderId; }
        public void setOrderId(long orderId) { this.orderId = orderId; }
        public String getOrderStatus() { return orderStatus; }
        public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
        public String getShopName() { return shopName; }
        public void setShopName(String shopName) { this.shopName = shopName; }
        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
        public BigDecimal getDeliveryFee() { return deliveryFee; }
        public void setDeliveryFee(BigDecimal deliveryFee) { this.deliveryFee = deliveryFee; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public Timestamp getCreatedAt() { return createdAt; }
        public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    }

    /** One product line inside an order. */
    public static class OrderItemDetails {
        private long productId;
        private String productName;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;

        public long getProductId() { return productId; }
        public void setProductId(long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
        public BigDecimal getLineTotal() { return lineTotal; }
        public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    }

    /** An order together with its products, delivery address and payment. */
    public static class OrderDetails extends OrderSummary {
        private List<OrderItemDetails> items = new ArrayList<OrderItemDetails>();
        private String addressLabel;
        private String addressLine;
        private String paymentMethod;
        private String paymentStatus;

        public List<OrderItemDetails> getItems() { return items; }
        public void setItems(List<OrderItemDetails> items) { this.items = items; }
        public String getAddressLabel() { return addressLabel; }
        public void setAddressLabel(String addressLabel) { this.addressLabel = addressLabel; }
        public String getAddressLine() { return addressLine; }
        public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public String getPaymentStatus() { return paymentStatus; }
        public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    }

    /** An order as seen by the owner of the shop that must prepare it. */
    public static class ShopOrder {
        private long orderId;
        private String orderStatus;
        private String shopName;
        private String customerName;
        private String itemsText;
        private BigDecimal totalAmount;
        private Timestamp createdAt;
        private Timestamp scheduledFor;

        public Timestamp getScheduledFor() { return scheduledFor; }
        public void setScheduledFor(Timestamp scheduledFor) { this.scheduledFor = scheduledFor; }

        public long getOrderId() { return orderId; }
        public void setOrderId(long orderId) { this.orderId = orderId; }
        public String getOrderStatus() { return orderStatus; }
        public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
        public String getShopName() { return shopName; }
        public void setShopName(String shopName) { this.shopName = shopName; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getItemsText() { return itemsText; }
        public void setItemsText(String itemsText) { this.itemsText = itemsText; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public Timestamp getCreatedAt() { return createdAt; }
        public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    }

    private static class OrderLine {
        final int productId;
        final String productName;
        final int quantity;
        final BigDecimal unitPrice;
        final BigDecimal lineTotal;

        OrderLine(int productId, String productName, int quantity, BigDecimal unitPrice) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }

    // ------------------------------------------------------------------
    // Placing and cancelling orders
    // ------------------------------------------------------------------

    /**
     * Places an order for everything in the cart inside one transaction:
     * validates the address and shop, re-reads prices and stock from the database,
     * reduces stock, then writes the order, its items and a pending cash payment.
     *
     * @throws OrderException for problems the customer can fix (message is safe to show)
     * @throws SQLException   for unexpected database failures (message must NOT be shown)
     */
    public long placeOrder(long customerId, long addressId, Map<Integer, CartItem> cart)
            throws SQLException, OrderException {
        return placeOrder(customerId, addressId, cart, null);
    }

    /** As above, with an optional requested drop-off time (null means as soon as possible). */
    public long placeOrder(long customerId, long addressId, Map<Integer, CartItem> cart,
            Timestamp scheduledFor) throws SQLException, OrderException {
        if (cart == null || cart.isEmpty()) {
            throw new OrderException("Your shopping cart is empty.");
        }
        if (scheduledFor != null && !SchemaSetup.scheduleAvailable()) {
            throw new OrderException("Choosing a drop-off time is not available right now. "
                    + "Please order for as soon as possible.");
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                long orderId = placeOrderInTransaction(con, customerId, addressId, cart, scheduledFor);
                con.commit();
                return orderId;
            } catch (SQLException | OrderException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private long placeOrderInTransaction(Connection con, long customerId, long addressId,
            Map<Integer, CartItem> cart, Timestamp scheduledFor) throws SQLException, OrderException {
        // 1. The address must belong to this customer.
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT ADDRESS_ID FROM ADDRESSES WHERE ADDRESS_ID = ? AND USER_ID = ?")) {
            ps.setLong(1, addressId);
            ps.setLong(2, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new OrderException("Please choose a valid delivery address.");
                }
            }
        }

        // 2. Re-read each product (sorted by ID so concurrent orders lock in the same order).
        String productSql = "SELECT P.SHOP_ID, P.PRODUCT_NAME, P.PRICE, P.STOCK_QUANTITY, "
                + "P.IS_AVAILABLE, S.IS_OPEN, S.APPROVAL_STATUS, S.SHOP_NAME "
                + "FROM PRODUCTS P INNER JOIN SHOPS S ON S.SHOP_ID = P.SHOP_ID "
                + "WHERE P.PRODUCT_ID = ?";
        String stockSql = "UPDATE PRODUCTS SET STOCK_QUANTITY = STOCK_QUANTITY - ? "
                + "WHERE PRODUCT_ID = ? AND STOCK_QUANTITY >= ? AND IS_AVAILABLE = TRUE";

        List<OrderLine> lines = new ArrayList<OrderLine>();
        Integer shopId = null;
        BigDecimal subtotal = BigDecimal.ZERO;

        for (Map.Entry<Integer, CartItem> entry : new TreeMap<Integer, CartItem>(cart).entrySet()) {
            CartItem item = entry.getValue();
            if (item == null || item.getQuantity() <= 0) {
                throw new OrderException("Your cart contains an invalid item. Please review it.");
            }
            int productId = entry.getKey();
            int quantity = item.getQuantity();

            try (PreparedStatement ps = con.prepareStatement(productSql)) {
                ps.setInt(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new OrderException("An item in your cart no longer exists. Please review your cart.");
                    }
                    String name = rs.getString("PRODUCT_NAME");
                    int currentShop = rs.getInt("SHOP_ID");
                    boolean shopOpen = rs.getBoolean("IS_OPEN")
                            && "APPROVED".equals(rs.getString("APPROVAL_STATUS"));
                    if (!shopOpen) {
                        throw new OrderException(rs.getString("SHOP_NAME")
                                + " is not accepting orders right now.");
                    }
                    if (!rs.getBoolean("IS_AVAILABLE") || rs.getInt("STOCK_QUANTITY") < quantity) {
                        throw new OrderException("Not enough stock for " + name
                                + ". Please lower the quantity in your cart.");
                    }
                    if (shopId == null) {
                        shopId = currentShop;
                    } else if (shopId.intValue() != currentShop) {
                        throw new OrderException(
                                "Your cart has items from more than one shop. Please order from one shop at a time.");
                    }
                    OrderLine line = new OrderLine(productId, name, quantity, rs.getBigDecimal("PRICE"));
                    lines.add(line);
                    subtotal = subtotal.add(line.lineTotal);
                }
            }

            // 3. Reduce stock atomically; fails if someone else bought it first.
            try (PreparedStatement ps = con.prepareStatement(stockSql)) {
                ps.setInt(1, quantity);
                ps.setInt(2, productId);
                ps.setInt(3, quantity);
                if (ps.executeUpdate() != 1) {
                    throw new OrderException(
                            "An item just sold out. Please review your cart and try again.");
                }
            }
        }
        if (shopId == null) {
            throw new OrderException("Your shopping cart is empty.");
        }

        // 4. Insert the order.
        BigDecimal total = subtotal.add(DELIVERY_FEE);
        long orderId;
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO ORDERS (CUSTOMER_ID, SHOP_ID, ADDRESS_ID, ORDER_STATUS, "
                + "SUBTOTAL, DELIVERY_FEE, TOTAL_AMOUNT) VALUES (?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, customerId);
            ps.setInt(2, shopId);
            ps.setLong(3, addressId);
            ps.setString(4, "PENDING");
            ps.setBigDecimal(5, subtotal);
            ps.setBigDecimal(6, DELIVERY_FEE);
            ps.setBigDecimal(7, total);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) {
                    throw new SQLException("Could not generate order ID.");
                }
                orderId = rs.getLong(1);
            }
        }

        if (scheduledFor != null) {
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE ORDERS SET SCHEDULED_FOR = ? WHERE ORDER_ID = ?")) {
                ps.setTimestamp(1, scheduledFor);
                ps.setLong(2, orderId);
                ps.executeUpdate();
            }
        }

        // 5. Insert the order items.
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO ORDER_ITEMS (ORDER_ID, PRODUCT_ID, PRODUCT_NAME, QUANTITY, "
                + "UNIT_PRICE, LINE_TOTAL) VALUES (?, ?, ?, ?, ?, ?)")) {
            for (OrderLine line : lines) {
                ps.setLong(1, orderId);
                ps.setInt(2, line.productId);
                ps.setString(3, line.productName);
                ps.setInt(4, line.quantity);
                ps.setBigDecimal(5, line.unitPrice);
                ps.setBigDecimal(6, line.lineTotal);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        // 6. Pending cash-on-delivery payment.
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO PAYMENTS (ORDER_ID, PAYMENT_METHOD, PAYMENT_STATUS, AMOUNT) "
                + "VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, orderId);
            ps.setString(2, "CASH_ON_DELIVERY");
            ps.setString(3, "PENDING");
            ps.setBigDecimal(4, total);
            ps.executeUpdate();
        }
        return orderId;
    }

    /** Puts the stock of every item in the order back on the shelf. */
    private void restoreStock(Connection con, long orderId) throws SQLException {
        Map<Integer, Integer> quantities = new LinkedHashMap<Integer, Integer>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT PRODUCT_ID, QUANTITY FROM ORDER_ITEMS WHERE ORDER_ID = ?")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    quantities.put(rs.getInt("PRODUCT_ID"), rs.getInt("QUANTITY"));
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE PRODUCTS SET STOCK_QUANTITY = STOCK_QUANTITY + ? WHERE PRODUCT_ID = ?")) {
            for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
                ps.setInt(1, entry.getValue());
                ps.setInt(2, entry.getKey());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Cancels a customer's own order, but only while it is still PENDING. Restores stock. */
    public boolean cancelOrderByCustomer(long orderId, long customerId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE ORDERS SET ORDER_STATUS = 'CANCELLED' "
                    + "WHERE ORDER_ID = ? AND CUSTOMER_ID = ? AND ORDER_STATUS = 'PENDING'")) {
                ps.setLong(1, orderId);
                ps.setLong(2, customerId);
                if (ps.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
                restoreStock(con, orderId);
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // ------------------------------------------------------------------
    // Status changes by shop owners and admins
    // ------------------------------------------------------------------

    /**
     * Lets a shop owner move an order of one of their shops forward:
     * PENDING to CONFIRMED, CONFIRMED to PREPARING, or cancel before it leaves
     * the shop. Cancelling restores stock. Returns false if the move is not allowed.
     */
    public boolean updateStatusForShopOwner(long orderId, long ownerId, String newStatus)
            throws SQLException {
        String allowedFrom;
        if ("CONFIRMED".equals(newStatus)) {
            allowedFrom = "('PENDING')";
        } else if ("PREPARING".equals(newStatus)) {
            allowedFrom = "('CONFIRMED')";
        } else if ("CANCELLED".equals(newStatus)) {
            allowedFrom = "('PENDING', 'CONFIRMED', 'PREPARING')";
        } else {
            return false;
        }
        SchemaSetup.ensureOrderStatuses();
        String sql = "UPDATE ORDERS SET ORDER_STATUS = ? WHERE ORDER_ID = ? "
                + "AND ORDER_STATUS IN " + allowedFrom + " "
                + "AND SHOP_ID IN (SELECT SHOP_ID FROM SHOPS WHERE SHOP_OWNER_ID = ?)";
        new ShopOwnerDAO().ensureOwnerColumn();
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, newStatus);
                ps.setLong(2, orderId);
                ps.setLong(3, ownerId);
                if (ps.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
                if ("CANCELLED".equals(newStatus)) {
                    restoreStock(con, orderId);
                }
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /**
     * Admin override of an order's status. A cancelled order cannot be reopened
     * (its stock has already been released); cancelling restores stock.
     */
    public int updateStatusByAdmin(long orderId, String newStatus) throws SQLException {
        SchemaSetup.ensureOrderStatuses();
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String current;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT ORDER_STATUS FROM ORDERS WHERE ORDER_ID = ?")) {
                    ps.setLong(1, orderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return STATUS_NOT_FOUND;
                        }
                        current = rs.getString(1);
                    }
                }
                if ("CANCELLED".equals(current) && !"CANCELLED".equals(newStatus)) {
                    con.rollback();
                    return STATUS_LOCKED;
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE ORDERS SET ORDER_STATUS = ? WHERE ORDER_ID = ?")) {
                    ps.setString(1, newStatus);
                    ps.setLong(2, orderId);
                    ps.executeUpdate();
                }
                if ("CANCELLED".equals(newStatus) && !"CANCELLED".equals(current)) {
                    restoreStock(con, orderId);
                }
                con.commit();
                return STATUS_UPDATED;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // ------------------------------------------------------------------
    // Reading orders
    // ------------------------------------------------------------------

    public List<OrderSummary> getOrdersByCustomer(long customerId) throws SQLException {
        List<OrderSummary> orders = new ArrayList<OrderSummary>();
        String sql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.SUBTOTAL, O.DELIVERY_FEE, "
                + "O.TOTAL_AMOUNT, O.CREATED_AT, S.SHOP_NAME" + scheduleColumn() + " "
                + "FROM ORDERS O INNER JOIN SHOPS S ON S.SHOP_ID = O.SHOP_ID "
                + "WHERE O.CUSTOMER_ID = ? ORDER BY O.CREATED_AT DESC, O.ORDER_ID DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderSummary order = new OrderSummary();
                    fillSummary(order, rs);
                    orders.add(order);
                }
            }
        }
        return orders;
    }

    /** One order, only if it belongs to the customer; null otherwise. */
    public OrderDetails getOrderDetailsByCustomer(long orderId, long customerId)
            throws SQLException {
        String orderSql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.SUBTOTAL, O.DELIVERY_FEE, "
                + "O.TOTAL_AMOUNT, O.CREATED_AT, S.SHOP_NAME" + scheduleColumn() + ", "
                + "A.ADDRESS_LABEL, A.STREET_ADDRESS, A.SUBURB, A.CITY, A.POSTAL_CODE, "
                + "P.PAYMENT_METHOD, P.PAYMENT_STATUS "
                + "FROM ORDERS O "
                + "INNER JOIN SHOPS S ON S.SHOP_ID = O.SHOP_ID "
                + "INNER JOIN ADDRESSES A ON A.ADDRESS_ID = O.ADDRESS_ID "
                + "LEFT JOIN PAYMENTS P ON P.ORDER_ID = O.ORDER_ID "
                + "WHERE O.ORDER_ID = ? AND O.CUSTOMER_ID = ?";
        OrderDetails order;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(orderSql)) {
            ps.setLong(1, orderId);
            ps.setLong(2, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                order = new OrderDetails();
                fillSummary(order, rs);
                order.setAddressLabel(rs.getString("ADDRESS_LABEL"));
                order.setAddressLine(joinNonEmpty(rs.getString("STREET_ADDRESS"),
                        rs.getString("SUBURB"), rs.getString("CITY"), rs.getString("POSTAL_CODE")));
                order.setPaymentMethod(rs.getString("PAYMENT_METHOD"));
                order.setPaymentStatus(rs.getString("PAYMENT_STATUS"));
            }
            try (PreparedStatement itemPs = con.prepareStatement(
                    "SELECT PRODUCT_ID, PRODUCT_NAME, QUANTITY, UNIT_PRICE, LINE_TOTAL "
                    + "FROM ORDER_ITEMS WHERE ORDER_ID = ? ORDER BY ORDER_ITEM_ID")) {
                itemPs.setLong(1, orderId);
                List<OrderItemDetails> items = new ArrayList<OrderItemDetails>();
                try (ResultSet rs = itemPs.executeQuery()) {
                    while (rs.next()) {
                        OrderItemDetails item = new OrderItemDetails();
                        item.setProductId(rs.getLong("PRODUCT_ID"));
                        item.setProductName(rs.getString("PRODUCT_NAME"));
                        item.setQuantity(rs.getInt("QUANTITY"));
                        item.setUnitPrice(rs.getBigDecimal("UNIT_PRICE"));
                        item.setLineTotal(rs.getBigDecimal("LINE_TOTAL"));
                        items.add(item);
                    }
                }
                order.setItems(items);
            }
        }
        return order;
    }

    /** The newest orders (up to 50) for all shops the owner manages, with an items summary. */
    public List<ShopOrder> getOrdersForShopOwner(long ownerId) throws SQLException {
        List<ShopOrder> orders = new ArrayList<ShopOrder>();
        Map<Long, ShopOrder> byId = new LinkedHashMap<Long, ShopOrder>();
        String sql = "SELECT O.ORDER_ID, O.ORDER_STATUS, O.TOTAL_AMOUNT, O.CREATED_AT, "
                + "S.SHOP_NAME, U.FULL_NAME" + scheduleColumn() + " "
                + "FROM ORDERS O "
                + "INNER JOIN SHOPS S ON S.SHOP_ID = O.SHOP_ID "
                + "INNER JOIN USERS U ON U.USER_ID = O.CUSTOMER_ID "
                + "WHERE S.SHOP_OWNER_ID = ? "
                + "ORDER BY O.CREATED_AT DESC, O.ORDER_ID DESC FETCH FIRST 50 ROWS ONLY";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ShopOrder order = new ShopOrder();
                    order.setOrderId(rs.getLong("ORDER_ID"));
                    order.setOrderStatus(rs.getString("ORDER_STATUS"));
                    order.setTotalAmount(rs.getBigDecimal("TOTAL_AMOUNT"));
                    order.setCreatedAt(rs.getTimestamp("CREATED_AT"));
                    if (SchemaSetup.scheduleAvailable()) {
                        order.setScheduledFor(rs.getTimestamp("SCHEDULED_FOR"));
                    }
                    order.setShopName(rs.getString("SHOP_NAME"));
                    order.setCustomerName(rs.getString("FULL_NAME"));
                    order.setItemsText("");
                    orders.add(order);
                    byId.put(order.getOrderId(), order);
                }
            }
            if (orders.isEmpty()) {
                return orders;
            }
            StringBuilder placeholders = new StringBuilder();
            for (int i = 0; i < orders.size(); i++) {
                placeholders.append(i == 0 ? "?" : ", ?");
            }
            try (PreparedStatement itemPs = con.prepareStatement(
                    "SELECT ORDER_ID, PRODUCT_NAME, QUANTITY FROM ORDER_ITEMS WHERE ORDER_ID IN ("
                    + placeholders + ") ORDER BY ORDER_ITEM_ID")) {
                int index = 1;
                for (ShopOrder order : orders) {
                    itemPs.setLong(index++, order.getOrderId());
                }
                try (ResultSet rs = itemPs.executeQuery()) {
                    while (rs.next()) {
                        ShopOrder order = byId.get(rs.getLong("ORDER_ID"));
                        if (order != null) {
                            String text = rs.getInt("QUANTITY") + " \u00d7 " + rs.getString("PRODUCT_NAME");
                            order.setItemsText(order.getItemsText().isEmpty()
                                    ? text : order.getItemsText() + ", " + text);
                        }
                    }
                }
            }
        }
        return orders;
    }

    private void fillSummary(OrderSummary order, ResultSet rs) throws SQLException {
        order.setOrderId(rs.getLong("ORDER_ID"));
        order.setOrderStatus(rs.getString("ORDER_STATUS"));
        order.setShopName(rs.getString("SHOP_NAME"));
        order.setSubtotal(rs.getBigDecimal("SUBTOTAL"));
        order.setDeliveryFee(rs.getBigDecimal("DELIVERY_FEE"));
        order.setTotalAmount(rs.getBigDecimal("TOTAL_AMOUNT"));
        order.setCreatedAt(rs.getTimestamp("CREATED_AT"));
        if (SchemaSetup.scheduleAvailable()) {
            order.setScheduledFor(rs.getTimestamp("SCHEDULED_FOR"));
        }
    }

    /** ", O.SCHEDULED_FOR" when the column exists, otherwise nothing. */
    private static String scheduleColumn() {
        return SchemaSetup.scheduleAvailable() ? ", O.SCHEDULED_FOR" : "";
    }

    private static String joinNonEmpty(String... parts) {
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
