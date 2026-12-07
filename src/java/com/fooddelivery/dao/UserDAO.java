package com.fooddelivery.dao;

import com.fooddelivery.model.User;
import com.fooddelivery.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT USER_ID FROM USERS WHERE EMAIL = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT USER_ID, FULL_NAME, EMAIL, PHONE, PASSWORD_HASH, ROLE "
                + "FROM USERS WHERE EMAIL = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        return null;
    }

    /** Registers a self-service CUSTOMER account. Returns false if the email is taken. */
    public boolean registerCustomer(User user) throws SQLException {
        return createUser(user, "CUSTOMER");
    }

    /**
     * Creates an account with the given role (CUSTOMER, SHOP_OWNER, DRIVER or ADMIN).
     * Returns false when the email address is already registered.
     */
    public boolean createUser(User user, String role) throws SQLException {
        String sql = "INSERT INTO USERS (FULL_NAME, EMAIL, PHONE, PASSWORD_HASH, ROLE) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPhone());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, role);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                return false; // unique constraint on EMAIL
            }
            throw e;
        }
    }

    /** Lists users, optionally limited to one role (pass null for everyone). */
    public List<User> listUsers(String role) throws SQLException {
        List<User> users = new ArrayList<User>();
        String sql = "SELECT USER_ID, FULL_NAME, EMAIL, PHONE, PASSWORD_HASH, ROLE FROM USERS "
                + (role == null ? "" : "WHERE ROLE = ? ")
                + "ORDER BY FULL_NAME, USER_ID";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (role != null) {
                ps.setString(1, role);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User user = map(rs);
                    user.setPasswordHash(null); // never expose hashes to views
                    users.add(user);
                }
            }
        }
        return users;
    }

    public User findById(long userId) throws SQLException {
        String sql = "SELECT USER_ID, FULL_NAME, EMAIL, PHONE, PASSWORD_HASH, ROLE FROM USERS WHERE USER_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public boolean updateProfile(long userId, String fullName, String phone) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE USERS SET FULL_NAME = ?, PHONE = ? WHERE USER_ID = ?")) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setLong(3, userId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean updatePasswordHash(long userId, String passwordHash) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE USERS SET PASSWORD_HASH = ? WHERE USER_ID = ?")) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getLong("USER_ID"));
        user.setFullName(rs.getString("FULL_NAME"));
        user.setEmail(rs.getString("EMAIL"));
        user.setPhone(rs.getString("PHONE"));
        user.setPasswordHash(rs.getString("PASSWORD_HASH"));
        user.setRole(rs.getString("ROLE"));
        return user;
    }
}
