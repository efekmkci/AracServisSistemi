package com.aracservis.controller;

import com.aracservis.model.BaseUser;
import com.aracservis.model.Role;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.state.WorkOrderStateFactory;
import com.aracservis.pattern.strategy.PricingContext;
import com.aracservis.service.AuthService;
import com.aracservis.service.WorkOrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    private final AuthService authService;
    private final WorkOrderService workOrderService;

    public WorkOrderController(AuthService authService, WorkOrderService workOrderService) {
        this.authService = authService;
        this.workOrderService = workOrderService;
    }

    @GetMapping
    public List<WorkOrder> list(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                @RequestParam(value = "status", required = false) String status,
                                @RequestParam(value = "plate", required = false) String plate) {
        BaseUser user = authService.requireUser(token);
        return workOrderService.listWorkOrders(user, status, plate);
    }

    @PostMapping("/from-appointment/{appointmentId}")
    public WorkOrder createFromAppointment(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                           @PathVariable Long appointmentId,
                                           @RequestBody(required = false) Map<String, Object> body) {
        BaseUser staff = authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        String pricingType = body != null && body.get("pricingType") != null ? body.get("pricingType").toString() : "STANDARD";
        double extraPartsCost = body != null && body.get("extraPartsCost") != null && !body.get("extraPartsCost").toString().isBlank()
                ? Double.parseDouble(body.get("extraPartsCost").toString()) : 0.0;
        String notes = body != null && body.get("technicianNotes") != null ? body.get("technicianNotes").toString() : null;
        return workOrderService.createFromAppointment(appointmentId, staff, pricingType, extraPartsCost, notes);
    }

    @PostMapping
    public WorkOrder createDirect(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                  @RequestBody Map<String, Object> body) {
        BaseUser staff = authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        Long vehicleId = Long.parseLong(body.get("vehicleId").toString());
        Long serviceTypeId = Long.parseLong(body.get("serviceTypeId").toString());
        String pricingType = body.get("pricingType") != null ? body.get("pricingType").toString() : "STANDARD";
        double extraPartsCost = body.get("extraPartsCost") != null && !body.get("extraPartsCost").toString().isBlank()
                ? Double.parseDouble(body.get("extraPartsCost").toString()) : 0.0;
        String notes = body.get("technicianNotes") != null ? body.get("technicianNotes").toString() : "";
        return workOrderService.createDirect(vehicleId, serviceTypeId, staff, pricingType, extraPartsCost, notes);
    }

    @PutMapping("/{id}/status")
    public WorkOrder transitionStatus(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                      @PathVariable Long id,
                                      @RequestBody Map<String, String> body) {
        BaseUser staff = authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        return workOrderService.transitionStatus(id, body.get("targetStatus"), staff, body.get("technicianNotes"));
    }

    @PutMapping("/{id}/pricing")
    public WorkOrder updatePricing(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                   @PathVariable Long id,
                                   @RequestBody Map<String, Object> body) {
        BaseUser staff = authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        String pricingType = body.get("pricingType") != null ? body.get("pricingType").toString() : "STANDARD";
        double extraPartsCost = body.get("extraPartsCost") != null && !body.get("extraPartsCost").toString().isBlank()
                ? Double.parseDouble(body.get("extraPartsCost").toString()) : 0.0;
        Double basePrice = body.get("basePrice") != null && !body.get("basePrice").toString().isBlank()
                ? Double.parseDouble(body.get("basePrice").toString()) : null;
        String notes = body.get("technicianNotes") != null ? body.get("technicianNotes").toString() : null;
        return workOrderService.updatePricing(id, pricingType, extraPartsCost, basePrice, notes, staff);
    }

    @PostMapping("/pricing-preview")
    public Map<String, Object> previewPricing(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                              @RequestBody Map<String, Object> body) {
        authService.requireUser(token, Role.SERVICE_STAFF, Role.ADMIN);
        double basePrice = Double.parseDouble(body.get("basePrice").toString());
        String pricingType = body.get("pricingType") != null ? body.get("pricingType").toString() : "STANDARD";
        double extraPartsCost = body.get("extraPartsCost") != null && !body.get("extraPartsCost").toString().isBlank()
                ? Double.parseDouble(body.get("extraPartsCost").toString()) : 0.0;
        return workOrderService.previewPricing(basePrice, pricingType, extraPartsCost);
    }

    @GetMapping("/pricing-strategies")
    public List<Map<String, String>> pricingStrategies(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.requireUser(token);
        return PricingContext.listAvailableStrategies();
    }

    @GetMapping("/states")
    public List<Map<String, Object>> states(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.requireUser(token);
        return WorkOrderStateFactory.listAllStates();
    }
}
