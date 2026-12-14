package com.aracservis.model;

import java.time.LocalDateTime;
import java.util.List;

public class ServiceStaff extends BaseUser {

    private String specialization;
    private String employeeCode;

    public ServiceStaff() {
        super();
        this.role = Role.SERVICE_STAFF;
    }

    public ServiceStaff(Long id, String fullName, String email, String passwordHash, String phone,
                        boolean active, LocalDateTime createdAt, String specialization, String employeeCode) {
        super(id, fullName, email, passwordHash, phone, Role.SERVICE_STAFF, active, createdAt);
        this.specialization = specialization;
        this.employeeCode = employeeCode;
    }

    @Override
    public String getRoleDisplayName() {
        return Role.SERVICE_STAFF.getDisplayName();
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                "CUSTOMER_MANAGE",
                "VEHICLE_MANAGE",
                "APPOINTMENT_MANAGE",
                "WORKORDER_CREATE",
                "WORKORDER_STATE_TRANSITION",
                "WORKORDER_PRICING"
        );
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }
}
