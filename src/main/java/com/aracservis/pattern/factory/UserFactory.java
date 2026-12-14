package com.aracservis.pattern.factory;

import com.aracservis.model.Admin;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Customer;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;

import java.time.LocalDateTime;

/**
 * Desen 2 (Factory): UserFactory
 * Kullanıcı rolüne göre Customer, ServiceStaff veya Admin nesnesi üretir.
 */
public final class UserFactory {

    private UserFactory() {
    }

    public static BaseUser createUser(String roleStr,
                                      Long id,
                                      String fullName,
                                      String email,
                                      String passwordHash,
                                      String phone,
                                      boolean active,
                                      LocalDateTime createdAt,
                                      String address,
                                      String specialization,
                                      String employeeCode,
                                      String department) {
        Role role = Role.fromString(roleStr);
        return createUser(role, id, fullName, email, passwordHash, phone, active, createdAt,
                address, specialization, employeeCode, department);
    }

    public static BaseUser createUser(Role role,
                                      Long id,
                                      String fullName,
                                      String email,
                                      String passwordHash,
                                      String phone,
                                      boolean active,
                                      LocalDateTime createdAt,
                                      String address,
                                      String specialization,
                                      String employeeCode,
                                      String department) {
        if (role == null) {
            throw new IllegalArgumentException("Kullanıcı rolü belirtilmelidir.");
        }

        return switch (role) {
            case CUSTOMER -> new Customer(id, fullName, email, passwordHash, phone, active, createdAt, address);
            case SERVICE_STAFF -> new ServiceStaff(id, fullName, email, passwordHash, phone, active, createdAt, specialization, employeeCode);
            case ADMIN -> new Admin(id, fullName, email, passwordHash, phone, active, createdAt, department);
        };
    }

    public static BaseUser createNewUser(Role role, String fullName, String email, String passwordHash, String phone) {
        return createUser(role, null, fullName, email, passwordHash, phone, true, LocalDateTime.now(),
                null, null, null, null);
    }
}
