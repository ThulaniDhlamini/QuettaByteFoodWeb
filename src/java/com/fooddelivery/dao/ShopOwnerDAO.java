package com.fooddelivery.dao;

import com.fooddelivery.util.DBConnection;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ShopOwnerDAO {

    private static volatile boolean ownerColumnChecked = false;

    public void ensureOwnerColumn() throws SQLException {
        if (ownerColumnChecked) {
            return;
        }
        try (Connection connection = DBConnection.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet columns = metadata.getColumns(
                    null, "APP", "SHOPS", "SHOP_OWNER_ID")) {
                if (columns.next()) {
                    ownerColumnChecked = true;
                    return;
                }
            }

            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                        "ALTER TABLE APP.SHOPS ADD COLUMN SHOP_OWNER_ID BIGINT");
            } catch (SQLException e) {
                if (!"X0Y32".equals(e.getSQLState())) {
                    throw e;
                }
            }
            ownerColumnChecked = true;
        }
    }

    public List<ShopOwner> getShopOwners() throws SQLException {
        ensureOwnerColumn();
        List<ShopOwner> owners = new ArrayList<ShopOwner>();
        String sql = "SELECT USER_ID, FULL_NAME, EMAIL FROM APP.USERS "
                + "WHERE ROLE = 'SHOP_OWNER' ORDER BY FULL_NAME, USER_ID";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                ShopOwner owner = new ShopOwner();
                owner.setUserId(results.getLong("USER_ID"));
                owner.setFullName(results.getString("FULL_NAME"));
                owner.setEmail(results.getString("EMAIL"));
                owners.add(owner);
            }
        }
        return owners;
    }

    public void assignOwner(int shopId, Long ownerId) throws SQLException {
        ensureOwnerColumn();
        if (ownerId != null) {
            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT USER_ID FROM APP.USERS "
                         + "WHERE USER_ID = ? AND ROLE = 'SHOP_OWNER'")) {
                statement.setLong(1, ownerId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("Selected account is not a shop owner.");
                    }
                }
            }
        }

        String sql = "UPDATE APP.SHOPS SET SHOP_OWNER_ID = ? WHERE SHOP_ID = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (ownerId == null) {
                statement.setNull(1, java.sql.Types.BIGINT);
            } else {
                statement.setLong(1, ownerId);
            }
            statement.setInt(2, shopId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Shop was not found.");
            }
        }
    }

    public List<OwnedShop> getShopsForOwner(long ownerId) throws SQLException {
        ensureOwnerColumn();
        List<OwnedShop> shops = new ArrayList<OwnedShop>();
        String sql = "SELECT SHOP_ID, SHOP_NAME, DESCRIPTION, STREET_ADDRESS, SUBURB, CITY, IS_OPEN, APPROVAL_STATUS "
                + "FROM APP.SHOPS WHERE SHOP_OWNER_ID = ? "
                + "ORDER BY SHOP_NAME, SHOP_ID";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ownerId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    OwnedShop shop = new OwnedShop();
                    shop.setShopId(results.getInt("SHOP_ID"));
                    shop.setShopName(results.getString("SHOP_NAME"));
                    shop.setDescription(results.getString("DESCRIPTION"));
                    shop.setOpen(results.getBoolean("IS_OPEN"));
                    shop.setApproved("APPROVED".equalsIgnoreCase(results.getString("APPROVAL_STATUS")));
                    shop.setStreetAddress(results.getString("STREET_ADDRESS"));
                    shop.setSuburb(results.getString("SUBURB"));
                    shop.setCity(results.getString("CITY"));
                    shops.add(shop);
                }
            }
        }
        return shops;
    }

    public boolean updateAddress(long ownerId, int shopId,
            String streetAddress, String suburb, String city)
            throws SQLException {
        ensureOwnerColumn();
        String sql = "UPDATE APP.SHOPS SET STREET_ADDRESS = ?, SUBURB = ?, CITY = ? "
                + "WHERE SHOP_ID = ? AND SHOP_OWNER_ID = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, streetAddress);
            statement.setString(2, suburb);
            statement.setString(3, city);
            statement.setInt(4, shopId);
            statement.setLong(5, ownerId);
            return statement.executeUpdate() == 1;
        }
    }

    public static class ShopOwner {
        private long userId;
        private String fullName;
        private String email;

        public long getUserId() { return userId; }
        public void setUserId(long userId) { this.userId = userId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }

    /** Updates the public details of a shop the owner manages (name, description, address). */
    public boolean updateShopDetails(long ownerId, int shopId, String name, String description,
            String streetAddress, String suburb, String city) throws SQLException {
        ensureOwnerColumn();
        String sql = "UPDATE APP.SHOPS SET SHOP_NAME = ?, DESCRIPTION = ?, STREET_ADDRESS = ?, "
                + "SUBURB = ?, CITY = ? WHERE SHOP_ID = ? AND SHOP_OWNER_ID = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, description);
            statement.setString(3, streetAddress);
            statement.setString(4, suburb);
            statement.setString(5, city);
            statement.setInt(6, shopId);
            statement.setLong(7, ownerId);
            return statement.executeUpdate() == 1;
        }
    }

    /** Stores the map position of a shop the owner manages (best effort). */
    public void updateShopCoordinates(long ownerId, int shopId, Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return;
        }
        try {
            com.fooddelivery.util.SchemaSetup.ensureCoordinates();
            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "UPDATE APP.SHOPS SET LATITUDE = ?, LONGITUDE = ? WHERE SHOP_ID = ? AND SHOP_OWNER_ID = ?")) {
                statement.setDouble(1, latitude);
                statement.setDouble(2, longitude);
                statement.setInt(3, shopId);
                statement.setLong(4, ownerId);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            java.util.logging.Logger.getLogger(ShopOwnerDAO.class.getName())
                    .log(java.util.logging.Level.WARNING, "Could not store shop coordinates", e);
        }
    }

    /** Opens or closes the owner's shop. Only approved shops can be opened. */
    public boolean setOpen(long ownerId, int shopId, boolean open) throws SQLException {
        ensureOwnerColumn();
        String sql = "UPDATE APP.SHOPS SET IS_OPEN = ? WHERE SHOP_ID = ? AND SHOP_OWNER_ID = ?"
                + (open ? " AND APPROVAL_STATUS = 'APPROVED'" : "");
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, open);
            statement.setInt(2, shopId);
            statement.setLong(3, ownerId);
            return statement.executeUpdate() == 1;
        }
    }

    public static class OwnedShop {
        private String description;
        private boolean open;
        private boolean approved;
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public boolean isOpen() { return open; }
        public void setOpen(boolean open) { this.open = open; }
        public boolean isApproved() { return approved; }
        public void setApproved(boolean approved) { this.approved = approved; }
        private int shopId;
        private String shopName;
        private String streetAddress;
        private String suburb;
        private String city;

        public int getShopId() { return shopId; }
        public void setShopId(int shopId) { this.shopId = shopId; }
        public String getShopName() { return shopName; }
        public void setShopName(String shopName) { this.shopName = shopName; }
        public String getStreetAddress() { return streetAddress; }
        public void setStreetAddress(String streetAddress) { this.streetAddress = streetAddress; }
        public String getSuburb() { return suburb; }
        public void setSuburb(String suburb) { this.suburb = suburb; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
    }
}
