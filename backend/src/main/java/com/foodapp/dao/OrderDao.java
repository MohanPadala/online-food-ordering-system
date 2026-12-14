package com.foodapp.dao;

import com.foodapp.model.CartItem;
import com.foodapp.model.Order;
import com.foodapp.model.OrderItem;
import com.foodapp.util.DBUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OrderDao {

    /**
     * Valid order status transitions. Enforced here so neither the frontend
     * nor a rogue API call can skip steps (e.g. PENDING -> DELIVERED directly).
     */
    private static final Map<String, List<String>> ALLOWED_TRANSITIONS = Map.of(
            "PENDING", List.of("PREPARING", "CANCELLED"),
            "PREPARING", List.of("OUT_FOR_DELIVERY", "CANCELLED"),
            "OUT_FOR_DELIVERY", List.of("DELIVERED"),
            "DELIVERED", List.of(),
            "CANCELLED", List.of()
    );

    public static boolean isValidTransition(String currentStatus, String newStatus) {
        List<String> allowed = ALLOWED_TRANSITIONS.get(currentStatus);
        return allowed != null && allowed.contains(newStatus);
    }

    /**
     * Converts the user's current cart into an order inside a single transaction:
     * 1. Read cart items
     * 2. Insert order + order_items (snapshotting price)
     * 3. Clear the cart
     * Rolls back entirely if any step fails.
     */
    public Order checkout(int userId, List<CartItem> cartItems) throws SQLException {
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Cannot checkout an empty cart");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem ci : cartItems) {
            total = total.add(ci.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            int orderId;
            String insertOrderSql =
                    "INSERT INTO orders (user_id, status, total_amount) VALUES (?, 'PENDING', ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setBigDecimal(2, total);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    orderId = keys.getInt(1);
                }
            }

            String insertItemSql =
                    "INSERT INTO order_items (order_id, menu_item_id, item_name, quantity, price_at_order_time) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertItemSql)) {
                for (CartItem ci : cartItems) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, ci.getMenuItemId());
                    ps.setString(3, ci.getItemName());
                    ps.setInt(4, ci.getQuantity());
                    ps.setBigDecimal(5, ci.getPrice());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            new CartDao().clearCart(conn, userId);

            conn.commit();
            return findById(orderId);

        } catch (Exception e) {
            if (conn != null) conn.rollback();
            throw new SQLException("Checkout failed, transaction rolled back", e);
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public List<Order> findOrdersForUser(int userId) throws SQLException {
        String sql = "SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapOrderRow(rs));
                }
            }
        }
        for (Order o : orders) {
            o.setItems(findItemsForOrder(o.getId()));
        }
        return orders;
    }

    /** All orders, for staff view. */
    public List<Order> findAllOrders() throws SQLException {
        String sql = "SELECT * FROM orders ORDER BY created_at DESC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                orders.add(mapOrderRow(rs));
            }
        }
        for (Order o : orders) {
            o.setItems(findItemsForOrder(o.getId()));
        }
        return orders;
    }

    public Order findById(int orderId) throws SQLException {
        String sql = "SELECT * FROM orders WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order o = mapOrderRow(rs);
                    o.setItems(findItemsForOrder(orderId));
                    return o;
                }
            }
        }
        return null;
    }

    /**
     * Updates status only if the transition is valid.
     * Returns false (no DB write) if the transition is illegal.
     */
    public boolean updateStatus(int orderId, String newStatus) throws SQLException {
        Order current = findById(orderId);
        if (current == null) return false;
        if (!isValidTransition(current.getStatus(), newStatus)) {
            return false;
        }
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, orderId);
            ps.executeUpdate();
        }
        return true;
    }

    private List<OrderItem> findItemsForOrder(int orderId) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE order_id = ?";
        List<OrderItem> items = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem oi = new OrderItem();
                    oi.setId(rs.getInt("id"));
                    oi.setOrderId(rs.getInt("order_id"));
                    oi.setMenuItemId(rs.getInt("menu_item_id"));
                    oi.setItemName(rs.getString("item_name"));
                    oi.setQuantity(rs.getInt("quantity"));
                    oi.setPriceAtOrderTime(rs.getBigDecimal("price_at_order_time"));
                    items.add(oi);
                }
            }
        }
        return items;
    }

    private Order mapOrderRow(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getInt("id"));
        o.setUserId(rs.getInt("user_id"));
        o.setStatus(rs.getString("status"));
        o.setTotalAmount(rs.getBigDecimal("total_amount"));
        o.setCreatedAt(rs.getTimestamp("created_at"));
        o.setUpdatedAt(rs.getTimestamp("updated_at"));
        return o;
    }
}
