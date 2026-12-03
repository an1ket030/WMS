package com.aniket.wms.domain.enums;

import com.aniket.wms.domain.exception.InvalidOrderStateException;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    CREATED,
    CONFIRMED,
    PICKING,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    public Set<OrderStatus> allowedNextStatuses() {
        return switch (this) {
            case CREATED -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(PICKING, CANCELLED);
            case PICKING -> EnumSet.of(SHIPPED);
            case SHIPPED -> EnumSet.of(DELIVERED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return target != null && allowedNextStatuses().contains(target);
    }

    public void validateTransitionTo(OrderStatus target) {
        if (!canTransitionTo(target)) {
            throw new InvalidOrderStateException(
                    "Invalid order status transition from " + this + " to " + target
            );
        }
    }

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
