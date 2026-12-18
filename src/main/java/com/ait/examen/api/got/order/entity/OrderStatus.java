package com.ait.examen.api.got.order.entity;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    CREATED,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED;

    public Set<OrderStatus> nextStates() {
        return switch (this) {
            case CREATED -> EnumSet.of(IN_TRANSIT, CANCELLED);
            case IN_TRANSIT -> EnumSet.of(DELIVERED, CANCELLED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return nextStates().contains(target);
    }
}
