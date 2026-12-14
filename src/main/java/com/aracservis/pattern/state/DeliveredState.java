package com.aracservis.pattern.state;

import java.util.List;

public class DeliveredState implements WorkOrderState {

    @Override
    public String getStatusCode() {
        return "TESLIM_EDILDI";
    }

    @Override
    public String getDisplayName() {
        return "Teslim Edildi";
    }

    @Override
    public List<String> getAllowedNextStatuses() {
        return List.of();
    }
}
