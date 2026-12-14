package com.aracservis.repository;

import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.builder.WorkOrderBuilder;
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
import java.util.Optional;

@Repository
public class WorkOrderRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String BASE_SELECT = """
            SELECT w.*,
                   c.full_name AS customer_name,
                   c.phone AS customer_phone,
                   v.plate AS vehicle_plate,
                   (v.brand || ' ' || v.model) AS vehicle_brand_model,
                   v.mileage AS vehicle_mileage,
                   s.full_name AS staff_name,
                   st.name AS service_type_name
            FROM work_orders w
            JOIN users c ON c.id = w.customer_id
            JOIN vehicles v ON v.id = w.vehicle_id
            JOIN service_types st ON st.id = w.service_type_id
            LEFT JOIN users s ON s.id = w.staff_id
            """;

    public WorkOrder save(WorkOrder workOrder) {
        workOrder.validate();
        return db.execute(conn -> {
            String sql = """
                    INSERT INTO work_orders (
                        appointment_id, vehicle_id, customer_id, staff_id, service_type_id,
                        status, pricing_type, base_price, extra_parts_cost, total_price,
                        technician_notes, completed_at, delivered_at, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                if (workOrder.getAppointmentId() != null) ps.setLong(1, workOrder.getAppointmentId());
                else ps.setNull(1, Types.INTEGER);

                ps.setLong(2, workOrder.getVehicleId());
                ps.setLong(3, workOrder.getCustomerId());

                if (workOrder.getStaffId() != null) ps.setLong(4, workOrder.getStaffId());
                else ps.setNull(4, Types.INTEGER);

                ps.setLong(5, workOrder.getServiceTypeId());
                ps.setString(6, workOrder.getStatus());
                ps.setString(7, workOrder.getPricingType());
                ps.setDouble(8, workOrder.getBasePrice());
                ps.setDouble(9, workOrder.getExtraPartsCost());
                ps.setDouble(10, workOrder.getTotalPrice());
                ps.setString(11, workOrder.getTechnicianNotes());
                ps.setString(12, workOrder.getCompletedAt() != null ? workOrder.getCompletedAt().toString() : null);
                ps.setString(13, workOrder.getDeliveredAt() != null ? workOrder.getDeliveredAt().toString() : null);
                ps.setString(14, (workOrder.getCreatedAt() != null ? workOrder.getCreatedAt() : LocalDateTime.now()).toString());

                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        workOrder.setId(keys.getLong(1));
                    }
                }
                return workOrder;
            }
        });
    }

    public WorkOrder update(WorkOrder workOrder) {
        workOrder.validate();
        return db.execute(conn -> {
            String sql = """
                    UPDATE work_orders
                    SET staff_id = ?, status = ?, pricing_type = ?, base_price = ?, extra_parts_cost = ?,
                        total_price = ?, technician_notes = ?, completed_at = ?, delivered_at = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (workOrder.getStaffId() != null) ps.setLong(1, workOrder.getStaffId());
                else ps.setNull(1, Types.INTEGER);

                ps.setString(2, workOrder.getStatus());
                ps.setString(3, workOrder.getPricingType());
                ps.setDouble(4, workOrder.getBasePrice());
                ps.setDouble(5, workOrder.getExtraPartsCost());
                ps.setDouble(6, workOrder.getTotalPrice());
                ps.setString(7, workOrder.getTechnicianNotes());
                ps.setString(8, workOrder.getCompletedAt() != null ? workOrder.getCompletedAt().toString() : null);
                ps.setString(9, workOrder.getDeliveredAt() != null ? workOrder.getDeliveredAt().toString() : null);
                ps.setLong(10, workOrder.getId());
                ps.executeUpdate();
                return workOrder;
            }
        });
    }

    public Optional<WorkOrder> findById(Long id) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE w.id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public Optional<WorkOrder> findByAppointmentId(Long appointmentId) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE w.appointment_id = ?")) {
                ps.setLong(1, appointmentId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        });
    }

    public List<WorkOrder> findByCustomerId(Long customerId) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + " WHERE w.customer_id = ? ORDER BY w.id DESC")) {
                ps.setLong(1, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<WorkOrder> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public List<WorkOrder> findAll(String status, String plate) {
        return db.execute(conn -> {
            StringBuilder sb = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
            List<Object> params = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                sb.append(" AND w.status = ? ");
                params.add(status.trim().toUpperCase());
            }
            if (plate != null && !plate.isBlank()) {
                sb.append(" AND lower(v.plate) LIKE ? ");
                params.add("%" + plate.trim().toLowerCase() + "%");
            }
            sb.append(" ORDER BY w.id DESC");

            try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<WorkOrder> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public long countAll() {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM work_orders");
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        });
    }

    public long countByStatus(String status) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM work_orders WHERE status = ?")) {
                ps.setString(1, status);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0;
                }
            }
        });
    }

    public double sumTotalRevenue() {
        return db.execute(conn -> {
            String sql = "SELECT COALESCE(SUM(total_price), 0) FROM work_orders WHERE status IN ('TAMAMLANDI', 'TESLIM_EDILDI')";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        });
    }

    private WorkOrder mapRow(ResultSet rs) throws SQLException {
        Long appointmentId = rs.getObject("appointment_id") != null ? rs.getLong("appointment_id") : null;
        Long staffId = rs.getObject("staff_id") != null ? rs.getLong("staff_id") : null;
        String completedAtStr = rs.getString("completed_at");
        String deliveredAtStr = rs.getString("delivered_at");

        WorkOrder wo = WorkOrderBuilder.builder()
                .withId(rs.getLong("id"))
                .withAppointmentId(appointmentId)
                .withVehicleId(rs.getLong("vehicle_id"))
                .withCustomerId(rs.getLong("customer_id"))
                .withStaffId(staffId)
                .withServiceTypeId(rs.getLong("service_type_id"))
                .withStatus(rs.getString("status"))
                .withPricingType(rs.getString("pricing_type"))
                .withBasePrice(rs.getDouble("base_price"))
                .withExtraPartsCost(rs.getDouble("extra_parts_cost"))
                .withTotalPrice(rs.getDouble("total_price"))
                .withTechnicianNotes(rs.getString("technician_notes"))
                .withCreatedAt(LocalDateTime.parse(rs.getString("created_at")))
                .withCompletedAt(completedAtStr != null ? LocalDateTime.parse(completedAtStr) : null)
                .withDeliveredAt(deliveredAtStr != null ? LocalDateTime.parse(deliveredAtStr) : null)
                .build();

        wo.setCustomerName(rs.getString("customer_name"));
        wo.setCustomerPhone(rs.getString("customer_phone"));
        wo.setVehiclePlate(rs.getString("vehicle_plate"));
        wo.setVehicleBrandModel(rs.getString("vehicle_brand_model"));
        wo.setVehicleMileage(rs.getInt("vehicle_mileage"));
        wo.setStaffName(rs.getString("staff_name"));
        wo.setServiceTypeName(rs.getString("service_type_name"));
        return wo;
    }
}
