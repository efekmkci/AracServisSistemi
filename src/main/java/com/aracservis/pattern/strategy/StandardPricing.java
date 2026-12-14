package com.aracservis.pattern.strategy;

public class StandardPricing implements PricingStrategy {

    @Override
    public String getCode() {
        return "STANDARD";
    }

    @Override
    public String getDisplayName() {
        return "Standart Fiyatlandırma";
    }

    @Override
    public String getDescription() {
        return "Servis temel ücreti + ek parça/işçilik bedeli (ek katsayı yok).";
    }

    @Override
    public double calculatePrice(double basePrice, double extraPartsCost) {
        return roundTwoDecimals(basePrice + extraPartsCost);
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
