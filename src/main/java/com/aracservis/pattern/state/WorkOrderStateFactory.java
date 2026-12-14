package com.aracservis.pattern.state;

import java.util.List;
import java.util.Map;

public final class WorkOrderStateFactory {

    private WorkOrderStateFactory() {
    }

    public static WorkOrderState fromStatus(String status) {
        if (status == null || status.isBlank()) {
            return new PendingState();
        }
        return switch (status.trim().toUpperCase()) {
            case "BEKLIYOR" -> new PendingState();
            case "ISLEME_ALINDI" -> new InProcessState();
            case "BAKIM_DEVAM_EDIYOR" -> new MaintenanceInProgressState();
            case "TAMAMLANDI" -> new CompletedState();
            case "TESLIM_EDILDI" -> new DeliveredState();
            case "IPTAL_EDILDI" -> new CancelledState();
            default -> throw new IllegalArgumentException("Bilinmeyen iş emri durumu: " + status);
        };
    }

    public static List<Map<String, Object>> listAllStates() {
        List<WorkOrderState> states = List.of(
                new PendingState(),
                new InProcessState(),
                new MaintenanceInProgressState(),
                new CompletedState(),
                new DeliveredState(),
                new CancelledState()
        );
        return states.stream()
                .map(s -> Map.<String, Object>of(
                        "code", s.getStatusCode(),
                        "displayName", s.getDisplayName(),
                        "allowedNext", s.getAllowedNextStatuses()
                ))
                .toList();
    }
}
