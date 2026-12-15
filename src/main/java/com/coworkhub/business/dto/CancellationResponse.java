package com.coworkhub.business.dto;

import java.math.BigDecimal;

import com.coworkhub.persistence.entity.BookingStatus;

/**
 * Resultado de cancelar una reserva (RF-08): el cargo aplicado y si las horas volvieron al plan.
 */
public record CancellationResponse(
        Long reservaId,
        BookingStatus estado,
        BigDecimal cargoCancelacion,
        boolean horasDevueltas,
        String detalle) {
}
