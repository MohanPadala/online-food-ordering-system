package com.foodapp.dao;

import com.foodapp.model.CartItem;
import com.foodapp.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CartDao {

    /** Cart items joined with menu_items so name/price come back in one query. */
    public List<CartItem> getCartForUser(int userId) throws SQLException {
        String sql = "SELECT ci.id, ci.user_id, ci.menu_item_id, ci.quantity, " +
                     "mi.name AS item_name, mi.price AS price " +
                     "FROM cart_items ci JOIN menu_items mi ON ci.menu_item_id = mi.id " +
                     "WHERE ci.user_id = ?";
        List<CartItem> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CartItem ci = new CartItem();
                    ci.setId(rs.getInt("id"));
                    ci.setUserId(rs.getInt("user_id"));
                    ci.setMenuItemId(rs.getInt("menu_item_id"));
                    ci.setQuantity(rs.getInt("quantity"));
                    ci.setItemName(rs.getString("item_name"));
                    ci.setPrice(rs.getBigDecimal("price"));
                    result.add(ci);
                }
            }
        }
        return result;
    }

    /** Adds an item, or increments quantity if it's already in the cart. */
    public void addOrIncrement(int userId, int menuItemId, int quantity) throws SQLException {
        String sql = "INSERT INTO cart_items (user_id, menu_item_id, quantity) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, menuItemId);
            ps.setInt(3, quantity);
            ps.executeUpdate();
        }
    }

    public void updateQuantity(int userId, int menuItemId, int quantity) throws SQLException {
        String sql = "UPDATE cart_items SET quantity = ? WHERE user_id = ? AND menu_item_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, userId);
            ps.setInt(3, menuItemId);
            ps.executeUpdate();
        }
    }

    public void removeItem(int userId, int menuItemId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND menu_item_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, menuItemId);
            ps.executeUpdate();
        }
    }

    public void clearCart(int userId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /** Same connection used so this can participate in the checkout transaction. */
    public void clearCart(Connection conn, int userId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
