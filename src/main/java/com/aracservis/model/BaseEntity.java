package com.aracservis.model;

import java.time.LocalDateTime;

/**
 * Abstract Class 2: BaseEntity
 * id, createdAt alanlarını ve soyut validate() metodunu tanımlayan temel varlık sınıfı.
 * Vehicle, Appointment, WorkOrder (ve ServiceType) sınıfları buradan türer.
 */
public abstract class BaseEntity {

    protected Long id;
    protected LocalDateTime createdAt;

    protected BaseEntity() {
        this.createdAt = LocalDateTime.now();
    }

    protected BaseEntity(Long id, LocalDateTime createdAt) {
        this.id = id;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public abstract void validate();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
