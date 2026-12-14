package com.aracservis.model;

import java.time.LocalDateTime;
import java.util.List;

public class Customer extends BaseUser {

    private String address;

    public Customer() {
        super();
        this.role = Role.CUSTOMER;
    }

    public Customer(Long id, String fullName, String email, String passwordHash, String phone,
                    boolean active, LocalDateTime createdAt, String address) {
        super(id, fullName, email, passwordHash, phone, Role.CUSTOMER, active, createdAt);
        this.address = address;
    }

    @Override
    public String getRoleDisplayName() {
        return Role.CUSTOMER.getDisplayName();
    }

    @Override
    public List<String> getPermissions() {
        return List.of(
                "PROFILE_UPDATE",
                "OWN_VEHICLE_MANAGE",
                "OWN_APPOINTMENT_MANAGE",
                "OWN_WORKORDER_VIEW",
                "OWN_HISTORY_VIEW"
        );
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
