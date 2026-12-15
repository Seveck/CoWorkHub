package com.coworkhub.persistence.entity;

import java.util.Set;

/**
 * Estado de una reserva. Las transiciones válidas están definidas en RN-09.
 */
public enum BookingStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED;

    /** Estados que ocupan la sala: dos reservas en estos estados no se pueden cruzar (RN-01). */
    public static final Set<BookingStatus> ACTIVE = Set.of(PENDING, CONFIRMED);
}
