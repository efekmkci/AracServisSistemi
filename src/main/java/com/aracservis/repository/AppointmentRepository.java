package com.aracservis.repository;

import com.aracservis.model.Appointment;
import com.aracservis.pattern.singleton.DatabaseManager;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class AppointmentRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String BASE_SELECT = """
            SELECT a.*,
                   u.full_name AS customer_name,
                   u.phone AS customer_phone,
                   v.plate AS vehicle_plate,
                   (v.brand || ' ' || v.model) AS vehicle_brand_model,
                   st.name AS service_type_name,
                   st.base_price AS service_base_price
            FROM appointments a
            JOIN users u ON u.id = a.customer_id
            JOIN vehicles v ON v.id = a.vehicle_id
            JOIN service_types st ON st.id = a.service_type_id
            """;

    public Appointment save(Appointment appointment) {
        appointment.validate();
        return db.execute(conn -> {
            String sql = """
                    INSERT INTO appointments (customer_id, vehicle_id, service_type_id, appointment_date, description, status, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, appointment.getCustomerId());
                ps.setLong(2, appointment.getVehicleId());
                ps.setLong(3, appointment.getServiceTypeId());
                ps.setString(4, appointment.getAppointmentDate().toString());
                ps.setString(5, appointment.getDescription());
                ps.setString(6, appointment.getStatus());
                ps.setString(7, (appointment.getCreatedAt() != null ? appointment.getCreatedAt() : LocalDateTime.now()).toString());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        appointment.setId(keys.getLong(1));
                    }
                }
                return appointment;
            }
        });
    }

    public void updateStatus(Long id, String status) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE appointments SET status = ? WHERE id = ?")) {
                ps.setString(1, status);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
        });
    }

    public Appointment update(Appointment appointment) {
        appointment.validate();
        return db.execute(conn -> {
            String sql = """
                    UPDATE appointments
                    SET service_type_id = ?, appointment_date = ?, description = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, appointment.getServiceTypeId());
                ps.setString(2, appointment.getAppointmentDate().toString());
                ps.setString(3, appointment.getDescription());
                ps.setLong(4, appointment.getId());
                ps.executeUpdate();
                return appointment;
            }
        });
    }

    public void deleteById(Long id) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM appointments WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        });
    }

    public boolean existsActiveByVehicleAndDate(Long vehicleId, LocalDate date) {
        return existsActiveByVehicleAndDateExcludingId(vehicleId, date, null);
    }

    public boolean existsActiveByVehicleAndDateExcludingId(Long vehicleId, LocalDate date, Long excludeId) {
        return db.execute(conn -> {
            String sql = excludeId == null
                    ? "SELECT COUNT(*) FROM appointments WHERE vehicle_id = ? AND appointment_date = ? AND status != 'IPTAL_EDILDI'"
                    : "SELECT COUNT(*) FROM appointments WHERE vehicle_id = ? AND appointment_date = ? AND status != 'IPTAL_EDILDI' AND id != ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, vehicleId);
                ps.setString(2, date.toString());
                if (excludeId != null) {
                    ps.setLong(3, excludeId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getLong(1) > 0;
                }
            }
        });
    }

    public Optional<Appointment> findById(Long id) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE a.id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public List<Appointment> findByCustomerId(Long customerId) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE a.customer_id = ? ORDER BY a.appointment_date DESC, a.id DESC")) {
                ps.setLong(1, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Appointment> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public List<Appointment> findFiltered(String date, String customer, String plate, Long serviceTypeId, String status) {
        return db.execute(conn -> {
            StringBuilder sb = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
            List<Object> params = new ArrayList<>();

            if (date != null && !date.isBlank()) {
                sb.append(" AND a.appointment_date = ? ");
                params.add(date.trim());
            }
            if (customer != null && !customer.isBlank()) {
                String pattern = "%" + customer.trim().toLowerCase() + "%";
                sb.append(" AND (lower(u.full_name) LIKE ? OR lower(u.phone) LIKE ?) ");
                params.add(pattern);
                params.add(pattern);
            }
            if (plate != null && !plate.isBlank()) {
                sb.append(" AND lower(v.plate) LIKE ? ");
                params.add("%" + plate.trim().toLowerCase() + "%");
            }
            if (serviceTypeId != null && serviceTypeId > 0) {
                sb.append(" AND a.service_type_id = ? ");
                params.add(serviceTypeId);
            }
            if (status != null && !status.isBlank()) {
                sb.append(" AND a.status = ? ");
                params.add(status.trim().toUpperCase());
            }

            sb.append(" ORDER BY a.appointment_date DESC, a.id DESC");

            try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<Appointment> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public long countAll() {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM appointments");
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        });
    }

    public long countByStatus(String status) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM appointments WHERE status = ?")) {
                ps.setString(1, status);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0;
                }
            }
        });
    }

    private Appointment mapRow(ResultSet rs) throws SQLException {
        Appointment a = new Appointment(
                rs.getLong("id"),
                LocalDateTime.parse(rs.getString("created_at")),
                rs.getLong("customer_id"),
                rs.getLong("vehicle_id"),
                rs.getLong("service_type_id"),
                LocalDate.parse(rs.getString("appointment_date")),
                rs.getString("description"),
                rs.getString("status")
        );
        a.setCustomerName(rs.getString("customer_name"));
        a.setCustomerPhone(rs.getString("customer_phone"));
        a.setVehiclePlate(rs.getString("vehicle_plate"));
        a.setVehicleBrandModel(rs.getString("vehicle_brand_model"));
        a.setServiceTypeName(rs.getString("service_type_name"));
        a.setServiceBasePrice(rs.getDouble("service_base_price"));
        return a;
    }
}
