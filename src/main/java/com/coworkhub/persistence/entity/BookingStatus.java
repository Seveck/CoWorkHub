package com.coworkhub.persistence.entity;

/**
 * Estado de una reserva. Las transiciones válidas están definidas en RN-09.
 */
public enum BookingStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED
}
