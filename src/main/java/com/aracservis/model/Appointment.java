package com.aracservis.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Appointment extends BaseEntity {

    private Long customerId;
    private Long vehicleId;
    private Long serviceTypeId;
    private LocalDate appointmentDate;
    private String description;
    private String status; // BEKLIYOR, ONAYLANDI, IPTAL_EDILDI, IS_EMRINE_DONUSTU

    // Görüntüleme alanları
    private String customerName;
    private String customerPhone;
    private String vehiclePlate;
    private String vehicleBrandModel;
    private String serviceTypeName;
    private double serviceBasePrice;

    public Appointment() {
        super();
        this.status = "BEKLIYOR";
    }

    public Appointment(Long id, LocalDateTime createdAt, Long customerId, Long vehicleId, Long serviceTypeId,
                       LocalDate appointmentDate, String description, String status) {
        super(id, createdAt);
        this.customerId = customerId;
        this.vehicleId = vehicleId;
        this.serviceTypeId = serviceTypeId;
        this.appointmentDate = appointmentDate;
        this.description = description;
        this.status = status != null ? status : "BEKLIYOR";
    }

    @Override
    public void validate() {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Randevu için müşteri bilgisi zorunludur.");
        }
        if (vehicleId == null || vehicleId <= 0) {
            throw new IllegalArgumentException("Randevu için araç seçilmelidir.");
        }
        if (serviceTypeId == null || serviceTypeId <= 0) {
            throw new IllegalArgumentException("Randevu için servis türü seçilmelidir.");
        }
        if (appointmentDate == null) {
            throw new IllegalArgumentException("Randevu tarihi zorunludur.");
        }
    }

    public String getStatusDisplayName() {
        if (status == null) return "Bekliyor";
        return switch (status) {
            case "BEKLIYOR" -> "Bekliyor";
            case "ONAYLANDI" -> "Onaylandı";
            case "IPTAL_EDILDI" -> "İptal Edildi";
            case "IS_EMRINE_DONUSTU" -> "İş Emrine Dönüştü";
            default -> status;
        };
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Long getServiceTypeId() {
        return serviceTypeId;
    }

    public void setServiceTypeId(Long serviceTypeId) {
        this.serviceTypeId = serviceTypeId;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public String getServiceTypeName() {
        return serviceTypeName;
    }

    public void setServiceTypeName(String serviceTypeName) {
        this.serviceTypeName = serviceTypeName;
    }

    public double getServiceBasePrice() {
        return serviceBasePrice;
    }

    public void setServiceBasePrice(double serviceBasePrice) {
        this.serviceBasePrice = serviceBasePrice;
    }
}
