package com.coworkhub.persistence.entity;

import java.util.Set;

/**
 * Estado de una reserva. Transiciones válidas (RN-09):
 * PENDING → CONFIRMED → COMPLETED, o PENDING/CONFIRMED → CANCELLED. Ninguna otra.
 */
public enum BookingStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED;

    /** Estados que ocupan la sala: dos reservas en estos estados no se pueden cruzar (RN-01). */
    public static final Set<BookingStatus> ACTIVE = Set.of(PENDING, CONFIRMED);

    public boolean canTransitionTo(BookingStatus next) {
        return switch (this) {
            case PENDING -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == COMPLETED || next == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
