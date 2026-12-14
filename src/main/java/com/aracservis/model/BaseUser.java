package com.aracservis.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Abstract Class 1: BaseUser
 * Customer, ServiceStaff ve Admin sınıflarının türediği soyut temel kullanıcı sınıfı.
 */
public abstract class BaseUser {

    protected Long id;
    protected String fullName;
    protected String email;
    @JsonIgnore
    protected String passwordHash;
    protected String phone;
    protected Role role;
    protected boolean active = true;
    protected LocalDateTime createdAt;

    protected BaseUser() {
        this.createdAt = LocalDateTime.now();
    }

    protected BaseUser(Long id, String fullName, String email, String passwordHash, String phone, Role role, boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.phone = phone;
        this.role = role;
        this.active = active;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public abstract String getRoleDisplayName();

    public abstract List<String> getPermissions();

    public void validate() {
        if (fullName == null || fullName.trim().length() < 2) {
            throw new IllegalArgumentException("Ad soyad en az 2 karakter olmalıdır.");
        }
        if (email == null || !email.contains("@") || email.trim().length() < 5) {
            throw new IllegalArgumentException("Geçerli bir e-posta adresi giriniz.");
        }
        if (phone == null || phone.trim().length() < 7) {
            throw new IllegalArgumentException("Geçerli bir telefon numarası giriniz.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Kullanıcı rolü belirtilmelidir.");
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
