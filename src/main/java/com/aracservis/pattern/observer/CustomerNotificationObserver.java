package com.aracservis.pattern.observer;

import com.aracservis.model.Notification;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.state.WorkOrderStateFactory;
import com.aracservis.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Desen 4 (Observer) - Somut Gözlemci 1:
 * İş emri durumu değiştiğinde müşteriye otomatik bildirim kaydı düşer.
 */
@Component
public class CustomerNotificationObserver implements WorkOrderObserver {

    private final NotificationRepository notificationRepository;

    public CustomerNotificationObserver(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void onWorkOrderStatusChanged(WorkOrder workOrder, String oldStatus, String newStatus) {
        String newStatusLabel = WorkOrderStateFactory.fromStatus(newStatus).getDisplayName();
        String plateText = workOrder.getVehiclePlate() != null ? workOrder.getVehiclePlate() : ("Araç #" + workOrder.getVehicleId());
        String serviceText = workOrder.getServiceTypeName() != null ? workOrder.getServiceTypeName() : "Servis İşlemi";

        String title;
        String message;

        if (oldStatus == null) {
            title = "Yeni İş Emri Oluşturuldu (#" + workOrder.getId() + ")";
            message = plateText + " plakalı aracınız için \"" + serviceText + "\" iş emri oluşturuldu. Güncel durum: " + newStatusLabel + ".";
        } else if ("TAMAMLANDI".equals(newStatus)) {
            title = "Aracınızın Bakımı Tamamlandı! (#" + workOrder.getId() + ")";
            message = plateText + " plakalı aracınızın \"" + serviceText + "\" işlemi tamamlandı. Toplam tutar: "
                    + String.format("%.2f TL", workOrder.getTotalPrice()) + ". Teslim almak için servisimize gelebilirsiniz.";
        } else if ("TESLIM_EDILDI".equals(newStatus)) {
            title = "Aracınız Teslim Edildi (#" + workOrder.getId() + ")";
            message = plateText + " plakalı aracınız teslim edildi ve bakım geçmişinize işlendi. Güvenli sürüşler dileriz.";
        } else if ("IPTAL_EDILDI".equals(newStatus)) {
            title = "İş Emri İptal Edildi (#" + workOrder.getId() + ")";
            message = plateText + " plakalı aracınıza ait #" + workOrder.getId() + " numaralı iş emri iptal edildi.";
        } else {
            String oldLabel = WorkOrderStateFactory.fromStatus(oldStatus).getDisplayName();
            title = "İş Emri Durumu Güncellendi (#" + workOrder.getId() + ")";
            message = plateText + " plakalı aracınızın \"" + serviceText + "\" iş emri '"
                    + oldLabel + "' durumundan '" + newStatusLabel + "' durumuna güncellendi.";
        }

        Notification notification = new Notification(
                null,
                workOrder.getCustomerId(),
                workOrder.getId(),
                title,
                message,
                false,
                LocalDateTime.now()
        );
        notificationRepository.save(notification);
    }
}
