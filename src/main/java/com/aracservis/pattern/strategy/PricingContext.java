package com.aracservis.pattern.strategy;

import java.util.List;
import java.util.Map;

public class PricingContext {

    private PricingStrategy strategy;

    public PricingContext(PricingStrategy strategy) {
        this.strategy = strategy != null ? strategy : new StandardPricing();
    }

    public PricingContext(String strategyCode) {
        this.strategy = resolveStrategy(strategyCode);
    }

    public static PricingStrategy resolveStrategy(String code) {
        if (code == null || code.isBlank()) {
            return new StandardPricing();
        }
        return switch (code.trim().toUpperCase()) {
            case "STANDARD", "STANDART" -> new StandardPricing();
            case "URGENT", "ACIL" -> new UrgentPricing();
            case "DISCOUNTED", "INDIRIMLI" -> new DiscountedPricing();
            default -> throw new IllegalArgumentException("Geçersiz fiyatlandırma stratejisi: " + code);
        };
    }

    public static List<Map<String, String>> listAvailableStrategies() {
        List<PricingStrategy> strategies = List.of(
                new StandardPricing(),
                new UrgentPricing(),
                new DiscountedPricing()
        );
        return strategies.stream()
                .map(s -> Map.of(
                        "code", s.getCode(),
                        "displayName", s.getDisplayName(),
                        "description", s.getDescription()
                ))
                .toList();
    }

    public void setStrategy(PricingStrategy strategy) {
        this.strategy = strategy;
    }

    public PricingStrategy getStrategy() {
        return strategy;
    }

    public double executeCalculation(double basePrice, double extraPartsCost) {
        if (basePrice < 0 || extraPartsCost < 0) {
            throw new IllegalArgumentException("Ücret değerleri negatif olamaz.");
        }
        return strategy.calculatePrice(basePrice, extraPartsCost);
    }
}
