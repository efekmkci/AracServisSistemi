package com.aracservis.controller;

import com.aracservis.model.BaseUser;
import com.aracservis.model.Vehicle;
import com.aracservis.service.AuthService;
import com.aracservis.service.VehicleService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final AuthService authService;
    private final VehicleService vehicleService;

    public VehicleController(AuthService authService, VehicleService vehicleService) {
        this.authService = authService;
        this.vehicleService = vehicleService;
    }

    @GetMapping
    public List<Vehicle> list(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                              @RequestParam(value = "q", required = false) String query) {
        BaseUser user = authService.requireUser(token);
        return vehicleService.listVehicles(user, query);
    }

    @PostMapping
    public Vehicle create(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                          @RequestBody Map<String, Object> body) {
        BaseUser user = authService.requireUser(token);
        Long customerId = toLong(body.get("customerId"));
        String plate = toStringVal(body.get("plate"));
        String brand = toStringVal(body.get("brand"));
        String model = toStringVal(body.get("model"));
        int year = toInt(body.get("year"), 0);
        int mileage = toInt(body.get("mileage"), 0);
        return vehicleService.createVehicle(user, customerId, plate, brand, model, year, mileage);
    }

    @PutMapping("/{id}")
    public Vehicle update(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                          @PathVariable Long id,
                          @RequestBody Map<String, Object> body) {
        BaseUser user = authService.requireUser(token);
        Long customerId = toLong(body.get("customerId"));
        String plate = toStringVal(body.get("plate"));
        String brand = toStringVal(body.get("brand"));
        String model = toStringVal(body.get("model"));
        int year = toInt(body.get("year"), 0);
        int mileage = toInt(body.get("mileage"), -1);
        return vehicleService.updateVehicle(user, id, customerId, plate, brand, model, year, mileage);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                      @PathVariable Long id) {
        BaseUser user = authService.requireUser(token);
        vehicleService.deleteVehicle(user, id);
        return Map.of("message", "Araç başarıyla silindi.");
    }

    private Long toLong(Object val) {
        if (val == null || val.toString().isBlank()) return null;
        return Long.parseLong(val.toString());
    }

    private int toInt(Object val, int def) {
        if (val == null || val.toString().isBlank()) return def;
        return Integer.parseInt(val.toString());
    }

    private String toStringVal(Object val) {
        return val != null ? val.toString() : null;
    }
}
