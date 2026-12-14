package com.aracservis.pattern.state;

import java.util.List;

public class MaintenanceInProgressState implements WorkOrderState {

    @Override
    public String getStatusCode() {
        return "BAKIM_DEVAM_EDIYOR";
    }

    @Override
    public String getDisplayName() {
        return "Bakım/Onarım Devam Ediyor";
    }

    @Override
    public List<String> getAllowedNextStatuses() {
        return List.of("TAMAMLANDI", "IPTAL_EDILDI");
    }
}
