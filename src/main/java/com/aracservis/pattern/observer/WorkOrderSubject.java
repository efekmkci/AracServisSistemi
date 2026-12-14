package com.aracservis.pattern.observer;

import com.aracservis.model.WorkOrder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Desen 4 (Observer): WorkOrderSubject
 * Gözlemcileri (CustomerNotificationObserver, MaintenanceHistoryObserver) yönetir ve
 * iş emri durumu değiştiğinde tüm gözlemcileri bilgilendirir.
 */
@Component
public class WorkOrderSubject {

    private final List<WorkOrderObserver> observers = new CopyOnWriteArrayList<>();

    public WorkOrderSubject(List<WorkOrderObserver> initialObservers) {
        if (initialObservers != null) {
            observers.addAll(initialObservers);
        }
    }

    public void attach(WorkOrderObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void detach(WorkOrderObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(WorkOrder workOrder, String oldStatus, String newStatus) {
        for (WorkOrderObserver observer : observers) {
            observer.onWorkOrderStatusChanged(workOrder, oldStatus, newStatus);
        }
    }
}
