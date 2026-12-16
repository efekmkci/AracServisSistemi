package com.aracservis.repository;

import com.aracservis.model.ServiceType;
import com.aracservis.pattern.singleton.DatabaseManager;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ServiceTypeRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    public ServiceType save(ServiceType st) {
        st.validate();
        return db.execute(conn -> {
            String sql = """
                    INSERT INTO service_types (name, description, base_price, estimated_duration_minutes, active, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, st.getName().trim());
                ps.setString(2, st.getDescription());
                ps.setDouble(3, st.getBasePrice());
                ps.setInt(4, st.getEstimatedDurationMinutes());
                ps.setInt(5, st.isActive() ? 1 : 0);
                ps.setString(6, (st.getCreatedAt() != null ? st.getCreatedAt() : LocalDateTime.now()).toString());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        st.setId(keys.getLong(1));
                    }
                }
                return st;
            }
        });
    }

    public ServiceType update(ServiceType st) {
        st.validate();
        return db.execute(conn -> {
            String sql = """
                    UPDATE service_types
                    SET name = ?, description = ?, base_price = ?, estimated_duration_minutes = ?, active = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, st.getName().trim());
                ps.setString(2, st.getDescription());
                ps.setDouble(3, st.getBasePrice());
                ps.setInt(4, st.getEstimatedDurationMinutes());
                ps.setInt(5, st.isActive() ? 1 : 0);
                ps.setLong(6, st.getId());
                ps.executeUpdate();
                return st;
            }
        });
    }

    public Optional<ServiceType> findById(Long id) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM service_types WHERE id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public List<ServiceType> findAll(boolean onlyActive) {
        return db.execute(conn -> {
            String sql = onlyActive
                    ? "SELECT * FROM service_types WHERE active = 1 ORDER BY name ASC"
                    : "SELECT * FROM service_types ORDER BY active DESC, id ASC";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                List<ServiceType> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        });
    }

    public long countAll() {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM service_types");
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        });
    }

    public boolean isReferenced(Long serviceTypeId) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM appointments WHERE service_type_id = ?")) {
                ps.setLong(1, serviceTypeId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getLong(1) > 0) return true;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM work_orders WHERE service_type_id = ?")) {
                ps.setLong(1, serviceTypeId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getLong(1) > 0;
                }
            }
        });
    }

    public void deleteById(Long id) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM service_types WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        });
    }

    private ServiceType mapRow(ResultSet rs) throws SQLException {
        return new ServiceType(
                rs.getLong("id"),
                LocalDateTime.parse(rs.getString("created_at")),
                rs.getString("name"),
                rs.getString("description"),
                rs.getDouble("base_price"),
                rs.getInt("estimated_duration_minutes"),
                rs.getInt("active") == 1
        );
    }
}
