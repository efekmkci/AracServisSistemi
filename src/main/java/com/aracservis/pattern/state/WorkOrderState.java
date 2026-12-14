package com.aracservis.pattern.state;

import com.aracservis.model.WorkOrder;

import java.util.List;

/**
 * Desen 3 (State): WorkOrderState
 * İş emri durum geçişlerini (Bekliyor -> İşleme Alındı -> Bakım/Onarım Devam Ediyor
 * -> Tamamlandı -> Teslim Edildi ve İptal Edildi) kontrol eder; geçersiz atlamaları engeller.
 */
public interface WorkOrderState {

    String getStatusCode();

    String getDisplayName();

    List<String> getAllowedNextStatuses();

    default WorkOrderState transitionTo(WorkOrder workOrder, String targetStatus) {
        if (targetStatus == null || targetStatus.isBlank()) {
            throw new IllegalArgumentException("Hedef iş emri durumu belirtilmelidir.");
        }
        String normalized = targetStatus.trim().toUpperCase();
        if (!getAllowedNextStatuses().contains(normalized)) {
            WorkOrderState target = WorkOrderStateFactory.fromStatus(normalized);
            throw new IllegalStateException(
                    "Geçersiz durum geçişi! '" + getDisplayName() + "' durumundan direkt '"
                            + target.getDisplayName() + "' durumuna geçilemez."
            );
        }
        return WorkOrderStateFactory.fromStatus(normalized);
    }
}
