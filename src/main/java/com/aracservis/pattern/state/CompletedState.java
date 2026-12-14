package com.aracservis.pattern.state;

import java.util.List;

public class CompletedState implements WorkOrderState {

    @Override
    public String getStatusCode() {
        return "TAMAMLANDI";
    }

    @Override
    public String getDisplayName() {
        return "Tamamlandı";
    }

    @Override
    public List<String> getAllowedNextStatuses() {
        return List.of("TESLIM_EDILDI");
    }
}
