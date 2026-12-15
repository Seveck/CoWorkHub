package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record BookingItemResponse(
        Long servicioId,
        String servicioNombre,
        Integer cantidad,
        BigDecimal precioUnitarioAplicado,
        BigDecimal subtotal) {
}
