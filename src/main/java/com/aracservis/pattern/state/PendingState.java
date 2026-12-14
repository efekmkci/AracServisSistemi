package com.aracservis.pattern.state;

import java.util.List;

public class PendingState implements WorkOrderState {

    @Override
    public String getStatusCode() {
        return "BEKLIYOR";
    }

    @Override
    public String getDisplayName() {
        return "Bekliyor";
    }

    @Override
    public List<String> getAllowedNextStatuses() {
        return List.of("ISLEME_ALINDI", "IPTAL_EDILDI");
    }
}
