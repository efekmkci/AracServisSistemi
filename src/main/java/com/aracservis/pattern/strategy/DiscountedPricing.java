package com.aracservis.pattern.strategy;

public class DiscountedPricing implements PricingStrategy {

    private static final double DISCOUNT_MULTIPLIER = 0.85;

    @Override
    public String getCode() {
        return "DISCOUNTED";
    }

    @Override
    public String getDisplayName() {
        return "İndirimli Fiyatlandırma (%15 İndirim)";
    }

    @Override
    public String getDescription() {
        return "Kampanya veya sadakat indirimi kapsamında servis temel ücretine %15 indirim uygulanır.";
    }

    @Override
    public double calculatePrice(double basePrice, double extraPartsCost) {
        return Math.round(((basePrice * DISCOUNT_MULTIPLIER) + extraPartsCost) * 100.0) / 100.0;
    }
}
