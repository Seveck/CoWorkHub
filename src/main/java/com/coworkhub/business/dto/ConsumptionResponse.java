package com.coworkhub.business.dto;

import java.math.BigDecimal;

/**
 * Consumo mensual de horas de un miembro (RF-10).
 */
public record ConsumptionResponse(
        Long miembroId,
        String mes,
        String plan,
        BigDecimal horasIncluidas,
        BigDecimal horasUsadas,
        BigDecimal horasRestantes,
        BigDecimal horasExcedentes) {
}
