package com.aracservis.repository;

import com.aracservis.model.MaintenanceHistory;
import com.aracservis.pattern.singleton.DatabaseManager;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class MaintenanceHistoryRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    private static final String BASE_SELECT = """
            SELECT mh.*, v.plate AS vehicle_plate, (v.brand || ' ' || v.model) AS vehicle_brand_model
            FROM maintenance_history mh
            JOIN vehicles v ON v.id = mh.vehicle_id
            """;

    public void upsertByWorkOrder(MaintenanceHistory history) {
        db.executeVoid(conn -> {
            String sql = """
                    INSERT INTO maintenance_history (
                        vehicle_id, work_order_id, service_type_name, performed_by_name,
                        mileage_at_service, notes, total_cost, status, service_date, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT(work_order_id) DO UPDATE SET
                        service_type_name = excluded.service_type_name,
                        performed_by_name = excluded.performed_by_name,
                        mileage_at_service = excluded.mileage_at_service,
                        notes = excluded.notes,
                        total_cost = excluded.total_cost,
                        status = excluded.status,
                        service_date = excluded.service_date
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, history.getVehicleId());
                if (history.getWorkOrderId() != null) ps.setLong(2, history.getWorkOrderId());
                else ps.setNull(2, Types.INTEGER);
                ps.setString(3, history.getServiceTypeName());
                ps.setString(4, history.getPerformedByName());
                ps.setInt(5, history.getMileageAtService());
                ps.setString(6, history.getNotes());
                ps.setDouble(7, history.getTotalCost());
                ps.setString(8, history.getStatus());
                ps.setString(9, (history.getServiceDate() != null ? history.getServiceDate() : LocalDateTime.now()).toString());
                ps.setString(10, (history.getCreatedAt() != null ? history.getCreatedAt() : LocalDateTime.now()).toString());
                ps.executeUpdate();
            }
        });
    }

    public List<MaintenanceHistory> findByCustomerId(Long customerId) {
        return db.execute(conn -> {
            String sql = BASE_SELECT + " WHERE v.customer_id = ? ORDER BY mh.service_date DESC, mh.id DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<MaintenanceHistory> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public List<MaintenanceHistory> findByVehicleId(Long vehicleId) {
        return db.execute(conn -> {
            String sql = BASE_SELECT + " WHERE mh.vehicle_id = ? ORDER BY mh.service_date DESC, mh.id DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, vehicleId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<MaintenanceHistory> list = new ArrayList<>();
                    while (rs.next()) list.add(mapRow(rs));
                    return list;
                }
            }
        });
    }

    public List<MaintenanceHistory> findAll() {
        return db.execute(conn -> {
            String sql = BASE_SELECT + " ORDER BY mh.service_date DESC, mh.id DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                List<MaintenanceHistory> list = new ArrayList<>();
                while (rs.next()) list.add(mapRow(rs));
                return list;
            }
        });
    }

    private MaintenanceHistory mapRow(ResultSet rs) throws SQLException {
        MaintenanceHistory mh = new MaintenanceHistory();
        mh.setId(rs.getLong("id"));
        mh.setVehicleId(rs.getLong("vehicle_id"));
        mh.setWorkOrderId(rs.getObject("work_order_id") != null ? rs.getLong("work_order_id") : null);
        mh.setVehiclePlate(rs.getString("vehicle_plate"));
        mh.setVehicleBrandModel(rs.getString("vehicle_brand_model"));
        mh.setServiceTypeName(rs.getString("service_type_name"));
        mh.setPerformedByName(rs.getString("performed_by_name"));
        mh.setMileageAtService(rs.getInt("mileage_at_service"));
        mh.setNotes(rs.getString("notes"));
        mh.setTotalCost(rs.getDouble("total_cost"));
        mh.setStatus(rs.getString("status"));
        mh.setServiceDate(LocalDateTime.parse(rs.getString("service_date")));
        mh.setCreatedAt(LocalDateTime.parse(rs.getString("created_at")));
        return mh;
    }
}
