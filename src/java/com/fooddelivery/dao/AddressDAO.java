package com.fooddelivery.dao;

import com.fooddelivery.model.Address;
import com.fooddelivery.util.DBConnection;
import com.fooddelivery.util.SchemaSetup;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AddressDAO {

    public static final int DELETED = 1;
    public static final int NOT_FOUND = 0;
    public static final int IN_USE = -1;

    public List<Address> getAddressesByUser(long userId) throws SQLException {
        List<Address> addresses = new ArrayList<Address>();
        String sql = "SELECT ADDRESS_ID, USER_ID, ADDRESS_LABEL, STREET_ADDRESS, SUBURB, "
                + "CITY, POSTAL_CODE, DELIVERY_INSTRUCTIONS "
                + "FROM ADDRESSES WHERE USER_ID = ? ORDER BY ADDRESS_ID DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Address address = new Address();
                    address.setAddressId(rs.getLong("ADDRESS_ID"));
                    address.setUserId(rs.getLong("USER_ID"));
                    address.setAddressLabel(rs.getString("ADDRESS_LABEL"));
                    address.setStreetAddress(rs.getString("STREET_ADDRESS"));
                    address.setSuburb(rs.getString("SUBURB"));
                    address.setCity(rs.getString("CITY"));
                    address.setPostalCode(rs.getString("POSTAL_CODE"));
                    address.setDeliveryInstructions(rs.getString("DELIVERY_INSTRUCTIONS"));
                    addresses.add(address);
                }
            }
        }
        return addresses;
    }

    /** Saves a new customer address (with map coordinates when known) and returns its ID. */
    public long addAddress(Address address, Double latitude, Double longitude) throws SQLException {
        long id = addAddress(address);
        if (latitude != null && longitude != null) {
            try {
                SchemaSetup.ensureCoordinates();
                try (Connection con = DBConnection.getConnection();
                     PreparedStatement ps = con.prepareStatement(
                             "UPDATE ADDRESSES SET LATITUDE = ?, LONGITUDE = ? WHERE ADDRESS_ID = ?")) {
                    ps.setDouble(1, latitude);
                    ps.setDouble(2, longitude);
                    ps.setLong(3, id);
                    ps.executeUpdate();
                }
            } catch (SQLException e) {
                // The address itself is saved; routes will fall back to searching by text.
                java.util.logging.Logger.getLogger(AddressDAO.class.getName())
                        .log(java.util.logging.Level.WARNING, "Could not store coordinates", e);
            }
        }
        return id;
    }

    /** Saves a new customer address and returns its generated ID. */
    public long addAddress(Address address) throws SQLException {
        String sql = "INSERT INTO ADDRESSES (USER_ID, ADDRESS_LABEL, STREET_ADDRESS, "
                + "SUBURB, CITY, POSTAL_CODE, DELIVERY_INSTRUCTIONS) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, address.getUserId());
            ps.setString(2, address.getAddressLabel());
            ps.setString(3, address.getStreetAddress());
            ps.setString(4, address.getSuburb());
            ps.setString(5, address.getCity());
            ps.setString(6, address.getPostalCode());
            ps.setString(7, address.getDeliveryInstructions());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        throw new SQLException("Could not generate address ID.");
    }

    /**
     * Deletes one of the customer's own addresses. Addresses that were used on a
     * past order are kept (orders reference them) and IN_USE is returned.
     */
    public int deleteAddress(long addressId, long userId) throws SQLException {
        String sql = "DELETE FROM ADDRESSES WHERE ADDRESS_ID = ? AND USER_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, addressId);
            ps.setLong(2, userId);
            return ps.executeUpdate() == 1 ? DELETED : NOT_FOUND;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                return IN_USE; // foreign key from ORDERS
            }
            throw e;
        }
    }
}
