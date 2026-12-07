package com.fooddelivery.dao;

import com.fooddelivery.model.Shop;
import com.fooddelivery.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ShopDAO {

    private static final String COLUMNS =
            "SHOP_ID, SHOP_NAME, DESCRIPTION, STREET_ADDRESS, SUBURB, CITY";
    private static final String OPEN_AND_APPROVED =
            "IS_OPEN = TRUE AND APPROVAL_STATUS = 'APPROVED'";

    /** Shops that are approved and currently open. Database errors propagate to the caller. */
    public List<Shop> getAvailableShops() throws SQLException {
        List<Shop> shops = new ArrayList<Shop>();
        String sql = "SELECT " + COLUMNS + " FROM SHOPS WHERE " + OPEN_AND_APPROVED
                + " ORDER BY SHOP_NAME";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                shops.add(map(rs));
            }
        }
        return shops;
    }

    /** One approved, open shop, or null when it does not exist or is closed. */
    public Shop findAvailableShop(int shopId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM SHOPS WHERE SHOP_ID = ? AND "
                + OPEN_AND_APPROVED;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, shopId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private Shop map(ResultSet rs) throws SQLException {
        Shop shop = new Shop();
        shop.setShopId(rs.getInt("SHOP_ID"));
        shop.setShopName(rs.getString("SHOP_NAME"));
        shop.setDescription(rs.getString("DESCRIPTION"));
        shop.setStreetAddress(rs.getString("STREET_ADDRESS"));
        shop.setSuburb(rs.getString("SUBURB"));
        shop.setCity(rs.getString("CITY"));
        return shop;
    }
}
