package com.aracservis.repository;

import com.aracservis.model.Vehicle;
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
public class VehicleRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String BASE_SELECT = """
            SELECT v.*, u.full_name AS customer_name, u.phone AS customer_phone
            FROM vehicles v
            JOIN users u ON u.id = v.customer_id
            """;

    public Vehicle save(Vehicle vehicle) {
        vehicle.validate();
        return db.execute(conn -> {
            String sql = """
                    INSERT INTO vehicles (customer_id, plate, brand, model, year, mileage, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, vehicle.getCustomerId());
                ps.setString(2, vehicle.getPlate().trim().toUpperCase());
                ps.setString(3, vehicle.getBrand().trim());
                ps.setString(4, vehicle.getModel().trim());
                ps.setInt(5, vehicle.getYear());
                ps.setInt(6, vehicle.getMileage());
                ps.setString(7, (vehicle.getCreatedAt() != null ? vehicle.getCreatedAt() : LocalDateTime.now()).toString());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        vehicle.setId(keys.getLong(1));
                    }
                }
                return vehicle;
            }
        });
    }

    public Vehicle update(Vehicle vehicle) {
        vehicle.validate();
        return db.execute(conn -> {
            String sql = """
                    UPDATE vehicles
                    SET customer_id = ?, plate = ?, brand = ?, model = ?, year = ?, mileage = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, vehicle.getCustomerId());
                ps.setString(2, vehicle.getPlate().trim().toUpperCase());
                ps.setString(3, vehicle.getBrand().trim());
                ps.setString(4, vehicle.getModel().trim());
                ps.setInt(5, vehicle.getYear());
                ps.setInt(6, vehicle.getMileage());
                ps.setLong(7, vehicle.getId());
                ps.executeUpdate();
                return vehicle;
            }
        });
    }

    public Optional<Vehicle> findById(Long id) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE v.id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Optional<Vehicle> findByPlate(String plate) {
        if (plate == null) return Optional.empty();
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE upper(v.plate) = upper(?)")) {
                ps.setString(1, plate.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public List<Vehicle> findByCustomerId(Long customerId) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE v.customer_id = ? ORDER BY v.id DESC")) {
                ps.setLong(1, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Vehicle> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                    return list;
                }
            }
        });
    }

    public List<Vehicle> searchAll(String query) {
        return db.execute(conn -> {
            if (query == null || query.isBlank()) {
                try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " ORDER BY v.id DESC");
                     ResultSet rs = ps.executeQuery()) {
                    List<Vehicle> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
            String pattern = "%" + query.trim().toLowerCase() + "%";
            String sql = BASE_SELECT + """
                     WHERE lower(v.plate) LIKE ? OR lower(v.brand) LIKE ? OR lower(v.model) LIKE ?
                        OR lower(u.full_name) LIKE ? OR lower(u.phone) LIKE ?
                     ORDER BY v.id DESC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 1; i <= 5; i++) {
                    ps.setString(i, pattern);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<Vehicle> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public long countAll() {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM vehicles");
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        });
    }

    public boolean hasActiveAppointmentsOrWorkOrders(Long vehicleId) {
        return db.execute(conn -> {
            String aptSql = "SELECT COUNT(*) FROM appointments WHERE vehicle_id = ? AND status IN ('BEKLIYOR', 'ONAYLANDI')";
            try (PreparedStatement ps = conn.prepareStatement(aptSql)) {
                ps.setLong(1, vehicleId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getLong(1) > 0) return true;
                }
            }
            String woSql = "SELECT COUNT(*) FROM work_orders WHERE vehicle_id = ? AND status IN ('BEKLIYOR', 'ISLEME_ALINDI', 'BAKIM_DEVAM_EDIYOR')";
            try (PreparedStatement ps = conn.prepareStatement(woSql)) {
                ps.setLong(1, vehicleId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getLong(1) > 0;
                }
            }
        });
    }

    public void deleteById(Long id) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM vehicles WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        });
    }

    private Vehicle mapRow(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle(
                rs.getLong("id"),
                LocalDateTime.parse(rs.getString("created_at")),
                rs.getLong("customer_id"),
                rs.getString("plate"),
                rs.getString("brand"),
                rs.getString("model"),
                rs.getInt("year"),
                rs.getInt("mileage")
        );
        v.setCustomerName(rs.getString("customer_name"));
        v.setCustomerPhone(rs.getString("customer_phone"));
        return v;
    }
}
