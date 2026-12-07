package com.fooddelivery.dao;

import com.fooddelivery.model.Product;
import com.fooddelivery.util.DBConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO {

    private static final String COLUMNS =
            "PRODUCT_ID, SHOP_ID, CATEGORY_ID, PRODUCT_NAME, DESCRIPTION, PRICE, "
            + "IMAGE_URL, STOCK_QUANTITY, IS_AVAILABLE";

    /** Only products whose shop is approved and open can be shown or ordered. */
    private static final String SHOP_IS_OPEN =
            "EXISTS (SELECT 1 FROM SHOPS S WHERE S.SHOP_ID = PRODUCTS.SHOP_ID "
            + "AND S.IS_OPEN = TRUE AND S.APPROVAL_STATUS = 'APPROVED')";

    public static class Category {
        private int categoryId;
        private String name;

        public int getCategoryId() { return categoryId; }
        public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setProductId(rs.getInt("PRODUCT_ID"));
        product.setShopId(rs.getInt("SHOP_ID"));
        product.setCategoryId(rs.getInt("CATEGORY_ID"));
        product.setProductName(rs.getString("PRODUCT_NAME"));
        product.setDescription(rs.getString("DESCRIPTION"));
        product.setPrice(rs.getBigDecimal("PRICE"));
        product.setImageUrl(rs.getString("IMAGE_URL"));
        product.setStockQuantity(rs.getInt("STOCK_QUANTITY"));
        product.setAvailable(rs.getBoolean("IS_AVAILABLE"));
        return product;
    }

    public List<Product> getProductsByShop(int shopId) throws SQLException {
        List<Product> products = new ArrayList<Product>();
        String sql = "SELECT " + COLUMNS + " FROM PRODUCTS "
                + "WHERE SHOP_ID = ? AND IS_AVAILABLE = TRUE AND STOCK_QUANTITY > 0 "
                + "AND " + SHOP_IS_OPEN + " ORDER BY PRODUCT_NAME";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, shopId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }
        }
        return products;
    }

    public Product getAvailableProduct(int productId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM PRODUCTS "
                + "WHERE PRODUCT_ID = ? AND IS_AVAILABLE = TRUE AND STOCK_QUANTITY > 0 "
                + "AND " + SHOP_IS_OPEN;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapProduct(rs);
                }
            }
        }
        return null;
    }

    public List<Product> getProductsByOwner(long ownerId) throws SQLException {
        List<Product> products = new ArrayList<Product>();
        String sql = "SELECT P.PRODUCT_ID, P.SHOP_ID, P.CATEGORY_ID, P.PRODUCT_NAME, "
                + "P.DESCRIPTION, P.PRICE, P.IMAGE_URL, P.STOCK_QUANTITY, P.IS_AVAILABLE "
                + "FROM APP.PRODUCTS P INNER JOIN APP.SHOPS S ON P.SHOP_ID = S.SHOP_ID "
                + "WHERE S.SHOP_OWNER_ID = ? ORDER BY P.SHOP_ID, P.PRODUCT_NAME";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }
        }
        return products;
    }

    /**
     * Category names for the menu form. The original project never showed the
     * categories table, so if it is missing this returns an empty list and the
     * page falls back to a plain numeric category ID field.
     */
    public List<Category> getCategories() {
        List<Category> categories = new ArrayList<Category>();
        String sql = "SELECT CATEGORY_ID, CATEGORY_NAME FROM APP.CATEGORIES ORDER BY CATEGORY_NAME";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Category category = new Category();
                category.setCategoryId(rs.getInt("CATEGORY_ID"));
                category.setName(rs.getString("CATEGORY_NAME"));
                categories.add(category);
            }
        } catch (SQLException e) {
            return new ArrayList<Category>();
        }
        return categories;
    }

    public boolean addProductForOwner(long ownerId, int shopId, int categoryId,
            String name, String description, BigDecimal price, String imageUrl,
            int stockQuantity) throws SQLException {
        String sql = "INSERT INTO APP.PRODUCTS (SHOP_ID, CATEGORY_ID, PRODUCT_NAME, DESCRIPTION, "
                + "PRICE, IMAGE_URL, STOCK_QUANTITY, IS_AVAILABLE) "
                + "SELECT SHOP_ID, ?, ?, ?, ?, ?, ?, TRUE FROM APP.SHOPS "
                + "WHERE SHOP_ID = ? AND SHOP_OWNER_ID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setString(2, name);
            ps.setString(3, description);
            ps.setBigDecimal(4, price);
            ps.setString(5, imageUrl);
            ps.setInt(6, stockQuantity);
            ps.setInt(7, shopId);
            ps.setLong(8, ownerId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Updates price, stock and visibility of a product, only if the owner owns its shop. */
    public boolean updateProductForOwner(long ownerId, int productId, BigDecimal price,
            int stockQuantity, boolean available) throws SQLException {
        String sql = "UPDATE APP.PRODUCTS SET PRICE = ?, STOCK_QUANTITY = ?, IS_AVAILABLE = ? "
                + "WHERE PRODUCT_ID = ? AND SHOP_ID IN "
                + "(SELECT SHOP_ID FROM APP.SHOPS WHERE SHOP_OWNER_ID = ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, price);
            ps.setInt(2, stockQuantity);
            ps.setBoolean(3, available);
            ps.setInt(4, productId);
            ps.setLong(5, ownerId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Edits name, description and photo of a product, only if the owner owns its shop. */
    public boolean updateProductDetailsForOwner(long ownerId, int productId, String name,
            String description, String imageUrl) throws SQLException {
        String sql = "UPDATE APP.PRODUCTS SET PRODUCT_NAME = ?, DESCRIPTION = ?, IMAGE_URL = ? "
                + "WHERE PRODUCT_ID = ? AND SHOP_ID IN "
                + "(SELECT SHOP_ID FROM APP.SHOPS WHERE SHOP_OWNER_ID = ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setString(3, imageUrl);
            ps.setInt(4, productId);
            ps.setLong(5, ownerId);
            return ps.executeUpdate() == 1;
        }
    }

    public static final int REMOVED = 1;
    public static final int HIDDEN_INSTEAD = 2;
    public static final int NOT_YOURS = 0;

    /**
     * Deletes a product. Items that appear on past orders cannot be deleted (order history
     * must stay intact), so they are hidden from the menu instead.
     */
    public int deleteProductForOwner(long ownerId, int productId) throws SQLException {
        String owned = "PRODUCT_ID = ? AND SHOP_ID IN (SELECT SHOP_ID FROM APP.SHOPS WHERE SHOP_OWNER_ID = ?)";
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM APP.PRODUCTS WHERE " + owned)) {
                ps.setInt(1, productId);
                ps.setLong(2, ownerId);
                return ps.executeUpdate() == 1 ? REMOVED : NOT_YOURS;
            } catch (SQLException e) {
                if (!"23503".equals(e.getSQLState())) {
                    throw e;
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE APP.PRODUCTS SET IS_AVAILABLE = FALSE WHERE " + owned)) {
                ps.setInt(1, productId);
                ps.setLong(2, ownerId);
                return ps.executeUpdate() == 1 ? HIDDEN_INSTEAD : NOT_YOURS;
            }
        }
    }
}
