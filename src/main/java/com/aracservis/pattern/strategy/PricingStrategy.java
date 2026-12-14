package com.aracservis.pattern.strategy;

/**
 * Desen 5 (Strategy): PricingStrategy
 * Farklı servis fiyatlandırma stratejilerini (Standart, Acil, İndirimli) soyutlar.
 */
public interface PricingStrategy {

    String getCode();

    String getDisplayName();

    String getDescription();

    double calculatePrice(double basePrice, double extraPartsCost);
}
