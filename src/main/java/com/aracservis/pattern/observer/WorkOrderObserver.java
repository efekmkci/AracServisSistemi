package com.aracservis.pattern.observer;

import com.aracservis.model.WorkOrder;

/**
 * Desen 4 (Observer): WorkOrderObserver
 * İş emri durumu değiştiğinde tetiklenen gözlemci arayüzü.
 */
public interface WorkOrderObserver {

    void onWorkOrderStatusChanged(WorkOrder workOrder, String oldStatus, String newStatus);
}
