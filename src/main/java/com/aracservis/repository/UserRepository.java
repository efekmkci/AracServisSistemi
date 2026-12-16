package com.aracservis.repository;

import com.aracservis.model.Admin;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Customer;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;
import com.aracservis.pattern.factory.UserFactory;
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
public class UserRepository {

    private final DatabaseManager db = DatabaseManager.getInstance();

    public BaseUser save(BaseUser user) {
        user.validate();
        return db.execute(conn -> {
            String sql = """
                    INSERT INTO users (full_name, email, password_hash, phone, role, address, specialization, employee_code, department, active, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, user.getFullName().trim());
                ps.setString(2, user.getEmail().trim().toLowerCase());
                ps.setString(3, user.getPasswordHash());
                ps.setString(4, user.getPhone().trim());
                ps.setString(5, user.getRole().name());
                ps.setString(6, user instanceof Customer c ? c.getAddress() : null);
                ps.setString(7, user instanceof ServiceStaff s ? s.getSpecialization() : null);
                ps.setString(8, user instanceof ServiceStaff s ? s.getEmployeeCode() : null);
                ps.setString(9, user instanceof Admin a ? a.getDepartment() : null);
                ps.setInt(10, user.isActive() ? 1 : 0);
                ps.setString(11, (user.getCreatedAt() != null ? user.getCreatedAt() : LocalDateTime.now()).toString());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setId(keys.getLong(1));
                    }
                }
                return user;
            }
        });
    }

    public BaseUser update(BaseUser user) {
        user.validate();
        return db.execute(conn -> {
            String sql = """
                    UPDATE users
                    SET full_name = ?, email = ?, phone = ?, address = ?, specialization = ?, employee_code = ?, department = ?, active = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFullName().trim());
                ps.setString(2, user.getEmail().trim().toLowerCase());
                ps.setString(3, user.getPhone().trim());
                ps.setString(4, user instanceof Customer c ? c.getAddress() : null);
                ps.setString(5, user instanceof ServiceStaff s ? s.getSpecialization() : null);
                ps.setString(6, user instanceof ServiceStaff s ? s.getEmployeeCode() : null);
                ps.setString(7, user instanceof Admin a ? a.getDepartment() : null);
                ps.setInt(8, user.isActive() ? 1 : 0);
                ps.setLong(9, user.getId());
                ps.executeUpdate();
                return user;
            }
        });
    }

    public void updatePassword(Long userId, String passwordHash) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
                ps.setString(1, passwordHash);
                ps.setLong(2, userId);
                ps.executeUpdate();
            }
        });
    }

    public Optional<BaseUser> findById(Long id) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                    return Optional.empty();
                }
            }
        });
    }

    public Optional<BaseUser> findByEmail(String email) {
        if (email == null) return Optional.empty();
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE lower(email) = lower(?)")) {
                ps.setString(1, email.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                    return Optional.empty();
                }
            }
        });
    }

    public List<BaseUser> findByRole(Role role) {
        return db.execute(conn -> {
            String sql = "SELECT * FROM users WHERE role = ? ORDER BY id DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, role.name());
                try (ResultSet rs = ps.executeQuery()) {
                    List<BaseUser> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                    return list;
                }
            }
        });
    }

    public List<BaseUser> searchCustomers(String query) {
        if (query == null || query.isBlank()) {
            return findByRole(Role.CUSTOMER);
        }
        String pattern = "%" + query.trim().toLowerCase() + "%";
        return db.execute(conn -> {
            String sql = """
                    SELECT DISTINCT u.*
                    FROM users u
                    LEFT JOIN vehicles v ON v.customer_id = u.id
                    WHERE u.role = 'CUSTOMER'
                      AND (lower(u.full_name) LIKE ? OR lower(u.phone) LIKE ? OR lower(u.email) LIKE ? OR lower(v.plate) LIKE ?)
                    ORDER BY u.id DESC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    List<BaseUser> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                    return list;
                }
            }
        });
    }

    public long countAll() {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users");
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        });
    }

    public long countByRole(Role role) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE role = ?")) {
                ps.setString(1, role.name());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0;
                }
            }
        });
    }

    public boolean hasAssignedWorkOrders(Long staffId) {
        return db.execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM work_orders WHERE staff_id = ?")) {
                ps.setLong(1, staffId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getLong(1) > 0;
                }
            }
        });
    }

    public void deleteById(Long id) {
        db.executeVoid(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        });
    }

    private BaseUser mapRow(ResultSet rs) throws SQLException {
        return UserFactory.createUser(
                rs.getString("role"),
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("phone"),
                rs.getInt("active") == 1,
                LocalDateTime.parse(rs.getString("created_at")),
                rs.getString("address"),
                rs.getString("specialization"),
                rs.getString("employee_code"),
                rs.getString("department")
        );
    }
}
