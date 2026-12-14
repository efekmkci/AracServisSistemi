package com.aracservis.pattern.observer;

import com.aracservis.model.MaintenanceHistory;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.state.WorkOrderStateFactory;
import com.aracservis.repository.MaintenanceHistoryRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Desen 4 (Observer) - Somut Gözlemci 2:
 * İş emri durumu değiştiğinde / tamamlandığında aracın bakım geçmişi tablosunu otomatik günceller.
 */
@Component
public class MaintenanceHistoryObserver implements WorkOrderObserver {

    private final MaintenanceHistoryRepository maintenanceHistoryRepository;

    public MaintenanceHistoryObserver(MaintenanceHistoryRepository maintenanceHistoryRepository) {
        this.maintenanceHistoryRepository = maintenanceHistoryRepository;
    }

    @Override
    public void onWorkOrderStatusChanged(WorkOrder workOrder, String oldStatus, String newStatus) {
        if (workOrder.getId() == null || workOrder.getVehicleId() == null) {
            return;
        }
        // İptal edilmediyse ya da daha önce kaydı varsa bakım geçmişini güncel tut
        MaintenanceHistory history = new MaintenanceHistory();
        history.setVehicleId(workOrder.getVehicleId());
        history.setWorkOrderId(workOrder.getId());
        history.setServiceTypeName(workOrder.getServiceTypeName() != null ? workOrder.getServiceTypeName() : "Genel Servis");
        history.setPerformedByName(workOrder.getStaffName() != null ? workOrder.getStaffName() : "Servis Ekibi");
        history.setMileageAtService(workOrder.getVehicleMileage());
        history.setNotes(workOrder.getTechnicianNotes() != null ? workOrder.getTechnicianNotes() : "");
        history.setTotalCost(workOrder.getTotalPrice());
        history.setStatus(WorkOrderStateFactory.fromStatus(newStatus).getDisplayName());
        history.setServiceDate(workOrder.getCompletedAt() != null ? workOrder.getCompletedAt() : LocalDateTime.now());
        history.setCreatedAt(LocalDateTime.now());

        maintenanceHistoryRepository.upsertByWorkOrder(history);
    }
}
