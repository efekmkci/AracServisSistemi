package com.aracservis.model;

import java.time.LocalDateTime;
import java.util.List;

public class Admin extends BaseUser {

    private String department;

    public Admin() {
        super();
        this.role = Role.ADMIN;
    }

    public Admin(Long id, String fullName, String email, String passwordHash, String phone,
                 boolean active, LocalDateTime createdAt, String department) {
        super(id, fullName, email, passwordHash, phone, Role.ADMIN, active, createdAt);
        this.department = department;
    }

    @Override
    public String getRoleDisplayName() {
        return Role.ADMIN.getDisplayName();
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                "STAFF_MANAGE",
                "SERVICE_TYPE_MANAGE",
                "ALL_APPOINTMENTS_VIEW",
                "ALL_WORKORDERS_VIEW",
                "DASHBOARD_SUMMARY",
                "CUSTOMER_MANAGE",
                "VEHICLE_MANAGE"
        );
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}
