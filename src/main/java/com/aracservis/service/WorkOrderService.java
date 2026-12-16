package com.aracservis.service;

import com.aracservis.config.ApiException;
import com.aracservis.model.Appointment;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceType;
import com.aracservis.model.Vehicle;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.builder.WorkOrderBuilder;
import com.aracservis.pattern.observer.MaintenanceHistoryObserver;
import com.aracservis.pattern.observer.WorkOrderSubject;
import com.aracservis.pattern.strategy.PricingContext;
import com.aracservis.repository.AppointmentRepository;
import com.aracservis.repository.ServiceTypeRepository;
import com.aracservis.repository.VehicleRepository;
import com.aracservis.repository.WorkOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final AppointmentRepository appointmentRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final WorkOrderSubject workOrderSubject;
    private final MaintenanceHistoryObserver maintenanceHistoryObserver;

    public WorkOrderService(WorkOrderRepository workOrderRepository,
                            AppointmentRepository appointmentRepository,
                            VehicleRepository vehicleRepository,
                            ServiceTypeRepository serviceTypeRepository,
                            WorkOrderSubject workOrderSubject,
                            MaintenanceHistoryObserver maintenanceHistoryObserver) {
        this.workOrderRepository = workOrderRepository;
        this.appointmentRepository = appointmentRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.workOrderSubject = workOrderSubject;
        this.maintenanceHistoryObserver = maintenanceHistoryObserver;
    }

    public List<WorkOrder> listWorkOrders(BaseUser requester, String status, String plate) {
        if (requester.getRole() == Role.CUSTOMER) {
            return workOrderRepository.findByCustomerId(requester.getId());
        }
        return workOrderRepository.findAll(status, plate);
    }

    /**
     * Randevudan Builder + Strategy desenleri ile İş Emri oluşturur ve Observer desenini tetikler.
     */
    public WorkOrder createFromAppointment(Long appointmentId, BaseUser staff, String pricingType,
                                           double extraPartsCost, String technicianNotes) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Randevu bulunamadı."));

        if ("IPTAL_EDILDI".equals(appointment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "İptal edilmiş randevudan iş emri oluşturulamaz.");
        }
        if ("IS_EMRINE_DONUSTU".equals(appointment.getStatus())
                || workOrderRepository.findByAppointmentId(appointmentId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu randevu için zaten bir iş emri oluşturulmuş.");
        }

        ServiceType serviceType = serviceTypeRepository.findById(appointment.getServiceTypeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servis türü bulunamadı."));

        // Desen 6 (Builder) + Desen 5 (Strategy)
        WorkOrder workOrder = WorkOrderBuilder.builder()
                .withAppointmentId(appointment.getId())
                .withVehicleId(appointment.getVehicleId())
                .withCustomerId(appointment.getCustomerId())
                .withStaffId(staff.getId())
                .withServiceTypeId(serviceType.getId())
                .withStatus("BEKLIYOR")
                .withPricingType(pricingType)
                .withBasePrice(serviceType.getBasePrice())
                .withExtraPartsCost(Math.max(0, extraPartsCost))
                .withTechnicianNotes(technicianNotes != null ? technicianNotes.trim() : appointment.getDescription())
                .withCreatedAt(LocalDateTime.now())
                .build();

        workOrder = workOrderRepository.save(workOrder);
        appointmentRepository.updateStatus(appointment.getId(), "IS_EMRINE_DONUSTU");

        WorkOrder loaded = workOrderRepository.findById(workOrder.getId()).orElse(workOrder);
        // Desen 4 (Observer)
        workOrderSubject.notifyObservers(loaded, null, loaded.getStatus());
        return loaded;
    }

    public WorkOrder createDirect(Long vehicleId, Long serviceTypeId, BaseUser staff, String pricingType,
                                  double extraPartsCost, String technicianNotes) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Araç bulunamadı."));
        ServiceType serviceType = serviceTypeRepository.findById(serviceTypeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servis türü bulunamadı."));

        WorkOrder workOrder = WorkOrderBuilder.builder()
                .withVehicleId(vehicle.getId())
                .withCustomerId(vehicle.getCustomerId())
                .withStaffId(staff.getId())
                .withServiceTypeId(serviceType.getId())
                .withStatus("BEKLIYOR")
                .withPricingType(pricingType)
                .withBasePrice(serviceType.getBasePrice())
                .withExtraPartsCost(Math.max(0, extraPartsCost))
                .withTechnicianNotes(technicianNotes != null ? technicianNotes.trim() : "")
                .withCreatedAt(LocalDateTime.now())
                .build();

        workOrder = workOrderRepository.save(workOrder);
        WorkOrder loaded = workOrderRepository.findById(workOrder.getId()).orElse(workOrder);
        workOrderSubject.notifyObservers(loaded, null, loaded.getStatus());
        return loaded;
    }

    /**
     * Desen 3 (State): İş emri durumunu geçerli kurallara göre ilerletir,
     * Desen 4 (Observer): Müşteriye bildirim düşer ve bakım geçmişini günceller.
     */
    public WorkOrder transitionStatus(Long workOrderId, String targetStatus, BaseUser staff, String technicianNotes) {
        WorkOrder workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "İş emri bulunamadı."));

        String oldStatus = workOrder.getStatus();

        // State deseni geçersiz geçişlerde IllegalStateException fırlatır
        workOrder.transitionTo(targetStatus);
        workOrder.setStaffId(staff.getId());
        if (technicianNotes != null && !technicianNotes.isBlank()) {
            workOrder.setTechnicianNotes(technicianNotes.trim());
        }

        workOrderRepository.update(workOrder);
        WorkOrder updated = workOrderRepository.findById(workOrderId).orElse(workOrder);

        // Observer deseni: bildirim + bakım geçmişi güncellemesi
        workOrderSubject.notifyObservers(updated, oldStatus, updated.getStatus());
        return updated;
    }

    /**
     * Desen 5 (Strategy): Seçilen fiyatlandırma stratejisi ile toplam servis ücretini hesaplar ve kaydeder.
     */
    public WorkOrder updatePricing(Long workOrderId, String pricingType, double extraPartsCost,
                                   Double customBasePrice, String technicianNotes, BaseUser staff) {
        WorkOrder workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "İş emri bulunamadı."));

        if ("TESLIM_EDILDI".equals(workOrder.getStatus()) || "IPTAL_EDILDI".equals(workOrder.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Teslim edilmiş veya iptal edilmiş iş emrinin ücreti değiştirilemez.");
        }

        double base = customBasePrice != null && customBasePrice >= 0 ? customBasePrice : workOrder.getBasePrice();
        double extra = Math.max(0, extraPartsCost);

        PricingContext context = new PricingContext(pricingType);
        double total = context.executeCalculation(base, extra);

        workOrder.setPricingType(context.getStrategy().getCode());
        workOrder.setBasePrice(base);
        workOrder.setExtraPartsCost(extra);
        workOrder.setTotalPrice(total);
        workOrder.setStaffId(staff.getId());
        if (technicianNotes != null) {
            workOrder.setTechnicianNotes(technicianNotes.trim());
        }

        workOrderRepository.update(workOrder);
        WorkOrder updated = workOrderRepository.findById(workOrderId).orElse(workOrder);
        // Bakım geçmişindeki tutar ve not bilgisini de senkronize et
        maintenanceHistoryObserver.onWorkOrderStatusChanged(updated, updated.getStatus(), updated.getStatus());
        return updated;
    }

    public Map<String, Object> previewPricing(double basePrice, String pricingType, double extraPartsCost) {
        PricingContext context = new PricingContext(pricingType);
        double total = context.executeCalculation(basePrice, Math.max(0, extraPartsCost));
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("pricingType", context.getStrategy().getCode());
        resp.put("strategyName", context.getStrategy().getDisplayName());
        resp.put("description", context.getStrategy().getDescription());
        resp.put("basePrice", basePrice);
        resp.put("extraPartsCost", Math.max(0, extraPartsCost));
        resp.put("totalPrice", total);
        return resp;
    }
}
