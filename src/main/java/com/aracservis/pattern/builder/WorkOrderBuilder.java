package com.aracservis.pattern.builder;

import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.state.WorkOrderStateFactory;
import com.aracservis.pattern.strategy.PricingContext;
import com.aracservis.pattern.strategy.PricingStrategy;

import java.time.LocalDateTime;

/**
 * Desen 6 (Builder): WorkOrderBuilder
 * İş emri (WorkOrder) nesnesini adım adım, tutarlı ve doğrulanmış biçimde oluşturur.
 */
public class WorkOrderBuilder {

    private Long id;
    private Long appointmentId;
    private Long vehicleId;
    private Long customerId;
    private Long staffId;
    private Long serviceTypeId;
    private String status = "BEKLIYOR";
    private PricingStrategy pricingStrategy = PricingContext.resolveStrategy("STANDARD");
    private double basePrice = 0.0;
    private double extraPartsCost = 0.0;
    private Double explicitTotalPrice;
    private String technicianNotes;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime completedAt;
    private LocalDateTime deliveredAt;

    public static WorkOrderBuilder builder() {
        return new WorkOrderBuilder();
    }

    public WorkOrderBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public WorkOrderBuilder withAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
        return this;
    }

    public WorkOrderBuilder withVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
        return this;
    }

    public WorkOrderBuilder withCustomerId(Long customerId) {
        this.customerId = customerId;
        return this;
    }

    public WorkOrderBuilder withStaffId(Long staffId) {
        this.staffId = staffId;
        return this;
    }

    public WorkOrderBuilder withServiceTypeId(Long serviceTypeId) {
        this.serviceTypeId = serviceTypeId;
        return this;
    }

    public WorkOrderBuilder withStatus(String status) {
        if (status != null && !status.isBlank()) {
            this.status = status.trim().toUpperCase();
        }
        return this;
    }

    public WorkOrderBuilder withPricingStrategy(PricingStrategy strategy) {
        if (strategy != null) {
            this.pricingStrategy = strategy;
        }
        return this;
    }

    public WorkOrderBuilder withPricingType(String pricingType) {
        this.pricingStrategy = PricingContext.resolveStrategy(pricingType);
        return this;
    }

    public WorkOrderBuilder withBasePrice(double basePrice) {
        this.basePrice = basePrice;
        return this;
    }

    public WorkOrderBuilder withExtraPartsCost(double extraPartsCost) {
        this.extraPartsCost = extraPartsCost;
        return this;
    }

    public WorkOrderBuilder withTotalPrice(double totalPrice) {
        this.explicitTotalPrice = totalPrice;
        return this;
    }

    public WorkOrderBuilder withTechnicianNotes(String technicianNotes) {
        this.technicianNotes = technicianNotes;
        return this;
    }

    public WorkOrderBuilder withCreatedAt(LocalDateTime createdAt) {
        if (createdAt != null) {
            this.createdAt = createdAt;
        }
        return this;
    }

    public WorkOrderBuilder withCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
        return this;
    }

    public WorkOrderBuilder withDeliveredAt(LocalDateTime deliveredAt) {
        this.deliveredAt = deliveredAt;
        return this;
    }

    public WorkOrder build() {
        WorkOrder workOrder = new WorkOrder();
        workOrder.setId(id);
        workOrder.setAppointmentId(appointmentId);
        workOrder.setVehicleId(vehicleId);
        workOrder.setCustomerId(customerId);
        workOrder.setStaffId(staffId);
        workOrder.setServiceTypeId(serviceTypeId);
        workOrder.setState(WorkOrderStateFactory.fromStatus(status));
        workOrder.setPricingType(pricingStrategy.getCode());
        workOrder.setBasePrice(basePrice);
        workOrder.setExtraPartsCost(extraPartsCost);

        double calculatedTotal = explicitTotalPrice != null
                ? explicitTotalPrice
                : new PricingContext(pricingStrategy).executeCalculation(basePrice, extraPartsCost);
        workOrder.setTotalPrice(calculatedTotal);

        workOrder.setTechnicianNotes(technicianNotes);
        workOrder.setCreatedAt(createdAt);
        workOrder.setCompletedAt(completedAt);
        workOrder.setDeliveredAt(deliveredAt);

        workOrder.validate();
        return workOrder;
    }
}
