package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record MembershipPlanResponse(
        Long id,
        String nombre,
        Integer horasIncluidasMes,
        BigDecimal descuentoExcedente,
        Integer maxReservasActivas) {
}
