package com.aracservis.model;

import com.aracservis.pattern.state.WorkOrderState;
import com.aracservis.pattern.state.WorkOrderStateFactory;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.util.List;

public class WorkOrder extends BaseEntity {

    private Long appointmentId;
    private Long vehicleId;
    private Long customerId;
    private Long staffId;
    private Long serviceTypeId;
    private String status; // BEKLIYOR, ISLEME_ALINDI, BAKIM_DEVAM_EDIYOR, TAMAMLANDI, TESLIM_EDILDI, IPTAL_EDILDI
    private String pricingType; // STANDARD, URGENT, DISCOUNTED
    private double basePrice;
    private double extraPartsCost;
    private double totalPrice;
    private String technicianNotes;
    private LocalDateTime completedAt;
    private LocalDateTime deliveredAt;

    @JsonIgnore
    private transient WorkOrderState state;

    // Görüntüleme alanları
    private String customerName;
    private String customerPhone;
    private String vehiclePlate;
    private String vehicleBrandModel;
    private int vehicleMileage;
    private String staffName;
    private String serviceTypeName;

    public WorkOrder() {
        super();
        this.status = "BEKLIYOR";
        this.pricingType = "STANDARD";
        this.state = WorkOrderStateFactory.fromStatus(this.status);
    }

    @Override
    public void validate() {
        if (vehicleId == null || vehicleId <= 0) {
            throw new IllegalArgumentException("İş emri için araç bilgisi zorunludur.");
        }
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("İş emri için müşteri bilgisi zorunludur.");
        }
        if (serviceTypeId == null || serviceTypeId <= 0) {
            throw new IllegalArgumentException("İş emri için servis türü zorunludur.");
        }
        if (basePrice < 0 || extraPartsCost < 0 || totalPrice < 0) {
            throw new IllegalArgumentException("Ücret alanları negatif olamaz.");
        }
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("İş emri durumu boş olamaz.");
        }
    }

    public WorkOrderState getState() {
        if (this.state == null) {
            this.state = WorkOrderStateFactory.fromStatus(this.status);
        }
        return this.state;
    }

    public void setState(WorkOrderState state) {
        this.state = state;
        if (state != null) {
            this.status = state.getStatusCode();
        }
    }

    public void transitionTo(String targetStatus) {
        WorkOrderState currentState = getState();
        WorkOrderState nextState = currentState.transitionTo(this, targetStatus);
        setState(nextState);
        if ("TAMAMLANDI".equals(nextState.getStatusCode())) {
            this.completedAt = LocalDateTime.now();
        } else if ("TESLIM_EDILDI".equals(nextState.getStatusCode())) {
            this.deliveredAt = LocalDateTime.now();
        }
    }

    public String getStatusDisplayName() {
        return getState().getDisplayName();
    }

    public List<String> getAllowedNextStatuses() {
        return getState().getAllowedNextStatuses();
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getStaffId() {
        return staffId;
    }

    public void setStaffId(Long staffId) {
        this.staffId = staffId;
    }

    public Long getServiceTypeId() {
        return serviceTypeId;
    }

    public void setServiceTypeId(Long serviceTypeId) {
        this.serviceTypeId = serviceTypeId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
        if (status != null && !status.isBlank()) {
            this.state = WorkOrderStateFactory.fromStatus(status);
        }
    }

    public String getPricingType() {
        return pricingType;
    }

    public void setPricingType(String pricingType) {
        this.pricingType = pricingType;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public double getExtraPartsCost() {
        return extraPartsCost;
    }

    public void setExtraPartsCost(double extraPartsCost) {
        this.extraPartsCost = extraPartsCost;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getTechnicianNotes() {
        return technicianNotes;
    }

    public void setTechnicianNotes(String technicianNotes) {
        this.technicianNotes = technicianNotes;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(LocalDateTime deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getVehiclePlate() {
        return vehiclePlate;
    }

    public void setVehiclePlate(String vehiclePlate) {
        this.vehiclePlate = vehiclePlate;
    }

    public String getVehicleBrandModel() {
        return vehicleBrandModel;
    }

    public void setVehicleBrandModel(String vehicleBrandModel) {
        this.vehicleBrandModel = vehicleBrandModel;
    }

    public int getVehicleMileage() {
        return vehicleMileage;
    }

    public void setVehicleMileage(int vehicleMileage) {
        this.vehicleMileage = vehicleMileage;
    }

    public String getStaffName() {
        return staffName;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }

    public String getServiceTypeName() {
        return serviceTypeName;
    }

    public void setServiceTypeName(String serviceTypeName) {
        this.serviceTypeName = serviceTypeName;
    }
}
