package com.coworkhub.business.service;

import java.time.YearMonth;

import com.coworkhub.business.dto.ConsumptionResponse;

/**
 * Consumo mensual de horas de un miembro (RF-10).
 */
public interface ConsumptionService {

    /**
     * Horas incluidas, usadas, restantes y excedentes del miembro en el mes.
     * Si month es nulo se usa el mes actual.
     */
    ConsumptionResponse monthlyConsumption(Long memberId, YearMonth month);
}
