package com.aracservis.controller;

import com.aracservis.config.ApiException;
import com.aracservis.model.BaseUser;
import com.aracservis.model.MaintenanceHistory;
import com.aracservis.model.Notification;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceType;
import com.aracservis.model.Vehicle;
import com.aracservis.repository.MaintenanceHistoryRepository;
import com.aracservis.repository.NotificationRepository;
import com.aracservis.repository.VehicleRepository;
import com.aracservis.service.AdminService;
import com.aracservis.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CustomerPortalController {

    private final AuthService authService;
    private final AdminService adminService;
    private final NotificationRepository notificationRepository;
    private final MaintenanceHistoryRepository maintenanceHistoryRepository;
    private final VehicleRepository vehicleRepository;

    public CustomerPortalController(AuthService authService,
                                    AdminService adminService,
                                    NotificationRepository notificationRepository,
                                    MaintenanceHistoryRepository maintenanceHistoryRepository,
                                    VehicleRepository vehicleRepository) {
        this.authService = authService;
        this.adminService = adminService;
        this.notificationRepository = notificationRepository;
        this.maintenanceHistoryRepository = maintenanceHistoryRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @GetMapping("/service-types")
    public List<ServiceType> listServiceTypes(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                              @RequestParam(value = "all", defaultValue = "false") boolean includeInactive) {
        if (includeInactive) {
            authService.requireUser(token, Role.ADMIN, Role.SERVICE_STAFF);
            return adminService.listServiceTypes(false);
        }
        return adminService.listServiceTypes(true);
    }

    @GetMapping("/notifications")
    public List<Notification> listNotifications(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        BaseUser user = authService.requireUser(token);
        return notificationRepository.findByUserId(user.getId());
    }

    @PutMapping("/notifications/{id}/read")
    public Map<String, String> markNotificationRead(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                                    @PathVariable Long id) {
        BaseUser user = authService.requireUser(token);
        notificationRepository.markAsRead(id, user.getId());
        return Map.of("message", "Bildirim okundu olarak işaretlendi.");
    }

    @PutMapping("/notifications/read-all")
    public Map<String, String> markAllRead(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        BaseUser user = authService.requireUser(token);
        notificationRepository.markAllAsRead(user.getId());
        return Map.of("message", "Tüm bildirimler okundu olarak işaretlendi.");
    }

    @GetMapping("/maintenance-history")
    public List<MaintenanceHistory> maintenanceHistory(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                                       @RequestParam(value = "vehicleId", required = false) Long vehicleId) {
        BaseUser user = authService.requireUser(token);
        if (user.getRole() == Role.CUSTOMER) {
            if (vehicleId != null) {
                Vehicle v = vehicleRepository.findById(vehicleId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Araç bulunamadı."));
                if (!v.getCustomerId().equals(user.getId())) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca kendi araçlarınızın bakım geçmişini görüntüleyebilirsiniz.");
                }
                return maintenanceHistoryRepository.findByVehicleId(vehicleId);
            }
            return maintenanceHistoryRepository.findByCustomerId(user.getId());
        }
        if (vehicleId != null) {
            return maintenanceHistoryRepository.findByVehicleId(vehicleId);
        }
        return maintenanceHistoryRepository.findAll();
    }
}
