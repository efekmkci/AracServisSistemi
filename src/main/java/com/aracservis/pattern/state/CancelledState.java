package com.aracservis.pattern.state;

import java.util.List;

public class CancelledState implements WorkOrderState {

    @Override
    public String getStatusCode() {
        return "IPTAL_EDILDI";
    }

    @Override
    public String getDisplayName() {
        return "İptal Edildi";
    }

    @Override
    public List<String> getAllowedNextStatuses() {
        return List.of();
    }
}
