package com.aracservis.model;

public enum Role {
    CUSTOMER("Müşteri"),
    SERVICE_STAFF("Servis Personeli"),
    ADMIN("Yönetici");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Role fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Kullanıcı rolü boş olamaz.");
        }
        String normalized = value.trim().toUpperCase();
        return switch (normalized) {
            case "CUSTOMER", "MUSTERI", "MÜŞTERİ" -> CUSTOMER;
            case "SERVICE_STAFF", "STAFF", "PERSONEL", "SERVIS_PERSONELI" -> SERVICE_STAFF;
            case "ADMIN", "YONETICI", "YÖNETİCİ" -> ADMIN;
            default -> throw new IllegalArgumentException("Geçersiz kullanıcı rolü: " + value);
        };
    }
}
