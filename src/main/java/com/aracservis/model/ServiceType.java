package com.aracservis.model;

import java.time.LocalDateTime;

public class ServiceType extends BaseEntity {

    private String name;
    private String description;
    private double basePrice;
    private int estimatedDurationMinutes;
    private boolean active = true;

    public ServiceType() {
        super();
    }

    public ServiceType(Long id, LocalDateTime createdAt, String name, String description,
                       double basePrice, int estimatedDurationMinutes, boolean active) {
        super(id, createdAt);
        this.name = name;
        this.description = description;
        this.basePrice = basePrice;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
        this.active = active;
    }

    @Override
    public void validate() {
        if (name == null || name.trim().length() < 2) {
            throw new IllegalArgumentException("Servis türü adı en az 2 karakter olmalıdır.");
        }
        if (basePrice < 0) {
            throw new IllegalArgumentException("Servis temel fiyatı negatif olamaz.");
        }
        if (estimatedDurationMinutes <= 0) {
            throw new IllegalArgumentException("Tahmini süre 0'dan büyük olmalıdır.");
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public int getEstimatedDurationMinutes() {
        return estimatedDurationMinutes;
    }

    public void setEstimatedDurationMinutes(int estimatedDurationMinutes) {
        this.estimatedDurationMinutes = estimatedDurationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
