package com.coworkhub.business.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * Criterios para buscar salas libres (RF-03). capacidadMinima y equipamientoIds son opcionales.
 */
public record AvailabilityRequest(
        Long sedeId,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        Integer capacidadMinima,
        Set<Long> equipamientoIds) {

    public int capacidadMinimaOrDefault() {
        return capacidadMinima == null ? 1 : capacidadMinima;
    }

    public Set<Long> equipamientoIdsOrEmpty() {
        return equipamientoIds == null ? Set.of() : equipamientoIds;
    }
}
