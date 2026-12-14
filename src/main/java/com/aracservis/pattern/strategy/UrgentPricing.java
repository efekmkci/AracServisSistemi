package com.aracservis.pattern.strategy;

public class UrgentPricing implements PricingStrategy {

    private static final double URGENT_MULTIPLIER = 1.25;

    @Override
    public String getCode() {
        return "URGENT";
    }

    @Override
    public String getDisplayName() {
        return "Acil Servis Fiyatlandırması (+%25)";
    }

    @Override
    public String getDescription() {
        return "Öncelikli acil servis işlemi için temel ücrete +%25 eklenir, ek parça maliyeti ilave edilir.";
    }

    @Override
    public double calculatePrice(double basePrice, double extraPartsCost) {
        return Math.round(((basePrice * URGENT_MULTIPLIER) + extraPartsCost) * 100.0) / 100.0;
    }
}
