package com.aracservis.pattern.state;

import java.util.List;

public class InProcessState implements WorkOrderState {

    @Override
    public String getStatusCode() {
        return "ISLEME_ALINDI";
    }

    @Override
    public String getDisplayName() {
        return "İşleme Alındı";
    }

    @Override
    public List<String> getAllowedNextStatuses() {
        return List.of("BAKIM_DEVAM_EDIYOR", "IPTAL_EDILDI");
    }
}
