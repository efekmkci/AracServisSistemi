package com.aracservis.controller;

import com.aracservis.model.BaseUser;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceType;
import com.aracservis.service.AdminService;
import com.aracservis.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AdminStaffController {

    private final AuthService authService;
    private final AdminService adminService;

    public AdminStaffController(AuthService authService, AdminService adminService) {
        this.authService = authService;
        this.adminService = adminService;
    }

    // --- Müşteri Yönetimi (Servis Personeli & Yönetici) ---
    @GetMapping("/customers")
    public List<BaseUser> searchCustomers(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                          @RequestParam(value = "q", required = false) String query) {
        authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        return adminService.searchCustomers(query);
    }

    @PostMapping("/customers")
    public BaseUser createCustomer(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                   @RequestBody Map<String, String> body) {
        authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        return adminService.createCustomerByStaff(
                body.get("fullName"),
                body.get("email"),
                body.get("password"),
                body.get("phone"),
                body.get("address")
        );
    }

    @PutMapping("/customers/{id}")
    public BaseUser updateCustomer(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                   @PathVariable Long id,
                                   @RequestBody Map<String, Object> body) {
        authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        Boolean active = body.get("active") != null ? Boolean.parseBoolean(body.get("active").toString()) : null;
        return adminService.updateCustomer(
                id,
                str(body.get("fullName")),
                str(body.get("email")),
                str(body.get("phone")),
                str(body.get("address")),
                active
        );
    }

    // --- Personel Yönetimi (Sadece Yönetici) ---
    @GetMapping("/admin/staff")
    public List<BaseUser> listStaff(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.requireUser(token, Role.ADMIN);
        return adminService.listStaff();
    }

    @PostMapping("/admin/staff")
    public BaseUser createStaff(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                @RequestBody Map<String, String> body) {
        authService.requireUser(token, Role.ADMIN);
        return adminService.createStaff(
                body.get("fullName"),
                body.get("email"),
                body.get("password"),
                body.get("phone"),
                body.get("specialization"),
                body.get("employeeCode")
        );
    }

    @PutMapping("/admin/staff/{id}")
    public BaseUser updateStaff(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                @PathVariable Long id,
                                @RequestBody Map<String, Object> body) {
        authService.requireUser(token, Role.ADMIN);
        Boolean active = body.get("active") != null ? Boolean.parseBoolean(body.get("active").toString()) : null;
        return adminService.updateStaff(
                id,
                str(body.get("fullName")),
                str(body.get("email")),
                str(body.get("phone")),
                str(body.get("specialization")),
                str(body.get("employeeCode")),
                active,
                str(body.get("newPassword"))
        );
    }

    @DeleteMapping("/admin/staff/{id}")
    public Map<String, String> deleteStaff(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                           @PathVariable Long id) {
        authService.requireUser(token, Role.ADMIN);
        adminService.deleteStaff(id);
        return Map.of("message", "Servis personeli kaydı silindi.");
    }

    // --- Servis Türü ve Fiyat Yönetimi (Sadece Yönetici) ---
    @PostMapping("/admin/service-types")
    public ServiceType createServiceType(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                         @RequestBody Map<String, Object> body) {
        authService.requireUser(token, Role.ADMIN);
        double basePrice = Double.parseDouble(body.get("basePrice").toString());
        int duration = body.get("estimatedDurationMinutes") != null && !body.get("estimatedDurationMinutes").toString().isBlank()
                ? Integer.parseInt(body.get("estimatedDurationMinutes").toString()) : 60;
        boolean active = body.get("active") == null || Boolean.parseBoolean(body.get("active").toString());
        return adminService.createServiceType(
                str(body.get("name")),
                str(body.get("description")),
                basePrice,
                duration,
                active
        );
    }

    @PutMapping("/admin/service-types/{id}")
    public ServiceType updateServiceType(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                         @PathVariable Long id,
                                         @RequestBody Map<String, Object> body) {
        authService.requireUser(token, Role.ADMIN);
        double basePrice = Double.parseDouble(body.get("basePrice").toString());
        int duration = body.get("estimatedDurationMinutes") != null && !body.get("estimatedDurationMinutes").toString().isBlank()
                ? Integer.parseInt(body.get("estimatedDurationMinutes").toString()) : 60;
        boolean active = body.get("active") == null || Boolean.parseBoolean(body.get("active").toString());
        return adminService.updateServiceType(
                id,
                str(body.get("name")),
                str(body.get("description")),
                basePrice,
                duration,
                active
        );
    }

    @DeleteMapping("/admin/service-types/{id}")
    public Map<String, String> deleteServiceType(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                                 @PathVariable Long id) {
        authService.requireUser(token, Role.ADMIN);
        adminService.deleteServiceType(id);
        return Map.of("message", "Servis türü başarıyla silindi.");
    }

    // --- Yönetici Özet Paneli (Sadece Yönetici) ---
    @GetMapping("/admin/dashboard")
    public Map<String, Object> dashboard(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.requireUser(token, Role.ADMIN);
        return adminService.getDashboardSummary();
    }

    private String str(Object val) {
        return val != null ? val.toString() : null;
    }
}
