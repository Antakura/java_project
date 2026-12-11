package com.delivery.repository.impl;

import com.delivery.model.Order;
import com.delivery.model.OrderItem;
import com.delivery.model.OrderStatus;
import com.delivery.repository.OrderRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class SqliteOrderRepository extends AbstractSqliteRepository<Order> implements OrderRepository {

    public SqliteOrderRepository(Connection connection) {
        super(connection, "order");
    }

    @Override
    protected String table() {
        return "orders";
    }

    @Override
    protected String insertColumns() {
        return "id_client, id_restaurant, id_courier, status, total_price, delivery_address, created_at";
    }

    @Override
    protected void bindFields(PreparedStatement ps, Order order, int offset) throws SQLException {
        ps.setLong(offset, order.getClientId());
        ps.setLong(offset + 1, order.getRestaurantId());
        if (order.getCourierId() == null) {
            ps.setNull(offset + 2, java.sql.Types.INTEGER);
        } else {
            ps.setLong(offset + 2, order.getCourierId());
        }
        ps.setString(offset + 3, order.getStatus().name());
        ps.setDouble(offset + 4, order.getTotalPrice());
        ps.setString(offset + 5, order.getDeliveryAddress());
        ps.setString(offset + 6, order.getCreatedAt().toString());
    }

    @Override
    public void save(Order order) {
        inTransaction("Error saving order", () -> {
            long orderId = order.getId();
            if (orderId == 0) {
                String sql = "INSERT INTO orders (id_client, id_restaurant, id_courier, status, "
                        + "total_price, delivery_address, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
                orderId = executeInsert(sql, ps -> bindFields(ps, order, 1));
                order.assignId(orderId);
            } else {
                String sql = "INSERT OR REPLACE INTO orders (id, id_client, id_restaurant, id_courier, "
                        + "status, total_price, delivery_address, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                long existingId = orderId;
                executeUpdate(sql, ps -> {
                    ps.setLong(1, existingId);
                    bindFields(ps, order, 2);
                });
            }

            long parentId = orderId;
            executeUpdate("DELETE FROM order_items WHERE id_order = ?", ps -> ps.setLong(1, parentId));
            String itemSql = "INSERT INTO order_items (id_order, id_product, quantity, price_at_order) "
                    + "VALUES (?, ?, ?, ?)";
            for (OrderItem item : order.getItems()) {
                executeUpdate(itemSql, ps -> {
                    ps.setLong(1, parentId);
                    ps.setLong(2, item.getProductId());
                    ps.setInt(3, item.getQuantity());
                    ps.setDouble(4, item.getPriceAtOrder());
                });
            }
        });
    }

    @Override
    public List<Order> findByClientId(long clientId) {
        return queryList("SELECT * FROM orders WHERE id_client = ? ORDER BY created_at DESC, id DESC",
                ps -> ps.setLong(1, clientId), this::readRow, "Error finding orders by client");
    }

    @Override
    public void delete(long id) {
        inTransaction("Error deleting order", () -> {
            executeUpdate("DELETE FROM order_items WHERE id_order = ?", ps -> ps.setLong(1, id));
            executeUpdate("DELETE FROM orders WHERE id = ?", ps -> ps.setLong(1, id));
        });
    }

    @Override
    protected Order readRow(ResultSet rs) throws SQLException {
        long orderId = rs.getLong("id");

        List<OrderItem> items = new ArrayList<>();
        String itemSql = "SELECT * FROM order_items WHERE id_order = ? ORDER BY id";
        try (PreparedStatement ps = connection.prepareStatement(itemSql)) {
            ps.setLong(1, orderId);
            try (ResultSet itemRs = ps.executeQuery()) {
                while (itemRs.next()) {
                    items.add(OrderItem.rehydrate(
                            itemRs.getLong("id"),
                            orderId,
                            itemRs.getLong("id_product"),
                            itemRs.getInt("quantity"),
                            itemRs.getDouble("price_at_order")));
                }
            }
        }

        return Order.rehydrate(
                orderId,
                rs.getLong("id_client"),
                rs.getLong("id_restaurant"),
                nullableLong(rs, "id_courier"),
                OrderStatus.valueOf(rs.getString("status")),
                rs.getDouble("total_price"),
                rs.getString("delivery_address"),
                Instant.parse(rs.getString("created_at")),
                items);
    }
}
