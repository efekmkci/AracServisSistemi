package com.aracservis.repository;

import com.aracservis.pattern.singleton.DatabaseManager;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class SessionRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    public record SessionRecord(String token, Long userId, String role, LocalDateTime createdAt) {}

    public void save(String token, Long userId, String role) {
        db.executeVoid(conn -> {
            String sql = "INSERT INTO sessions (token, user_id, role, created_at) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, token);
                ps.setLong(2, userId);
                ps.setString(3, role);
                ps.setString(4, LocalDateTime.now().toString());
                ps.executeUpdate();
            }
        });
    }

    public Optional<SessionRecord> findByToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM sessions WHERE token = ?")) {
                ps.setString(1, token.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(new SessionRecord(
                                rs.getString("token"),
                                rs.getLong("user_id"),
                                rs.getString("role"),
                                LocalDateTime.parse(rs.getString("created_at"))
                        ));
                    }
                    return Optional.empty();
                }
            }
        });
    }

    public void deleteByToken(String token) {
        if (token == null || token.isBlank()) return;
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM sessions WHERE token = ?")) {
                ps.setString(1, token.trim());
                ps.executeUpdate();
            }
        });
    }
}
