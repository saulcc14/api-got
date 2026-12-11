package com.ait.examen.api.got.order.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Estados de una orden y el único lugar donde se define su flujo:
 * <pre>
 * CREATED ──► IN_TRANSIT ──► DELIVERED
 *    │             │
 *    └──► CANCELLED ◄┘
 * </pre>
 */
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
