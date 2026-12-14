package com.aracservis.repository;

import com.aracservis.model.Notification;
import com.aracservis.pattern.singleton.DatabaseManager;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class NotificationRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    public Notification save(Notification notification) {
        return db.execute(conn -> {
            String sql = """
                    INSERT INTO notifications (user_id, work_order_id, title, message, is_read, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, notification.getUserId());
                if (notification.getWorkOrderId() != null) ps.setLong(2, notification.getWorkOrderId());
                else ps.setNull(2, Types.INTEGER);
                ps.setString(3, notification.getTitle());
                ps.setString(4, notification.getMessage());
                ps.setInt(5, notification.isRead() ? 1 : 0);
                ps.setString(6, (notification.getCreatedAt() != null ? notification.getCreatedAt() : LocalDateTime.now()).toString());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        notification.setId(keys.getLong(1));
                    }
                }
                return notification;
            }
        });
    }

    public List<Notification> findByUserId(Long userId) {
        return db.execute(conn -> {
            String sql = "SELECT * FROM notifications WHERE user_id = ? ORDER BY id DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Notification> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public void markAsRead(Long notificationId, Long userId) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?")) {
                ps.setLong(1, notificationId);
                ps.setLong(2, userId);
                ps.executeUpdate();
            }
        });
    }

    public void markAllAsRead(Long userId) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE notifications SET is_read = 1 WHERE user_id = ?")) {
                ps.setLong(1, userId);
                ps.executeUpdate();
            }
        });
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        Long woId = rs.getObject("work_order_id") != null ? rs.getLong("work_order_id") : null;
        return new Notification(
                rs.getLong("id"),
                rs.getLong("user_id"),
                woId,
                rs.getString("title"),
                rs.getString("message"),
                rs.getInt("is_read") == 1,
                LocalDateTime.parse(rs.getString("created_at"))
        );
    }
}
