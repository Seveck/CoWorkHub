package com.coworkhub.business.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.coworkhub.persistence.entity.BookingStatus;

public record BookingResponse(
        Long id,
        Long salaId,
        String salaNombre,
        Long sedeId,
        String sedeNombre,
        Long miembroId,
        String miembroNombre,
        LocalDateTime inicio,
        LocalDateTime fin,
        Integer asistentes,
        BookingStatus estado,
        BigDecimal horasIncluidas,
        BigDecimal costoSala,
        BigDecimal costoServicios,
        BigDecimal costoTotal,
        BigDecimal cargoCancelacion,
        List<BookingItemResponse> servicios) {
}
