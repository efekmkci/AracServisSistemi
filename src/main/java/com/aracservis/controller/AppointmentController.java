package com.aracservis.controller;

import com.aracservis.model.Appointment;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Role;
import com.aracservis.service.AppointmentService;
import com.aracservis.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AuthService authService;
    private final AppointmentService appointmentService;

    public AppointmentController(AuthService authService, AppointmentService appointmentService) {
        this.authService = authService;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public List<Appointment> list(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                  @RequestParam(value = "date", required = false) String date,
                                  @RequestParam(value = "customer", required = false) String customer,
                                  @RequestParam(value = "plate", required = false) String plate,
                                  @RequestParam(value = "serviceTypeId", required = false) Long serviceTypeId,
                                  @RequestParam(value = "status", required = false) String status) {
        BaseUser user = authService.requireUser(token);
        return appointmentService.listAppointments(user, date, customer, plate, serviceTypeId, status);
    }

    @PostMapping
    public Appointment create(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                              @RequestBody Map<String, Object> body) {
        BaseUser user = authService.requireUser(token);
        Long vehicleId = body.get("vehicleId") != null ? Long.parseLong(body.get("vehicleId").toString()) : null;
        Long serviceTypeId = body.get("serviceTypeId") != null ? Long.parseLong(body.get("serviceTypeId").toString()) : null;
        LocalDate date = (body.get("appointmentDate") != null && !body.get("appointmentDate").toString().isBlank())
                ? LocalDate.parse(body.get("appointmentDate").toString())
                : null;
        String description = body.get("description") != null ? body.get("description").toString() : "";
        return appointmentService.createAppointment(user, vehicleId, serviceTypeId, date, description);
    }

    @PutMapping("/{id}")
    public Appointment update(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                              @PathVariable Long id,
                              @RequestBody Map<String, Object> body) {
        authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        Long serviceTypeId = body.get("serviceTypeId") != null && !body.get("serviceTypeId").toString().isBlank()
                ? Long.parseLong(body.get("serviceTypeId").toString()) : null;
        LocalDate date = body.get("appointmentDate") != null && !body.get("appointmentDate").toString().isBlank()
                ? LocalDate.parse(body.get("appointmentDate").toString()) : null;
        String description = body.get("description") != null ? body.get("description").toString() : null;
        return appointmentService.updateAppointment(id, serviceTypeId, date, description);
    }

    @PutMapping("/{id}/approve")
    public Appointment approve(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                               @PathVariable Long id) {
        authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        return appointmentService.approveAppointment(id);
    }

    @PutMapping("/{id}/cancel")
    public Appointment cancel(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                              @PathVariable Long id) {
        BaseUser user = authService.requireUser(token);
        return appointmentService.cancelAppointment(user, id);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                      @PathVariable Long id) {
        BaseUser user = authService.requireUser(token);
        appointmentService.deleteAppointment(user, id);
        return Map.of("message", "Randevu kaydı başarıyla silindi.");
    }
}
