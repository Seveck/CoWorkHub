package com.coworkhub.business.dto;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Datos para crear una reserva. Si quien reserva es un MEMBER, miembroId se toma de su sesión.
 */
public record BookingRequest(
        @NotNull(message = "La sala es obligatoria")
        Long salaId,

        Long miembroId,

        @NotNull(message = "La fecha y hora de inicio es obligatoria")
        LocalDateTime inicio,

        @NotNull(message = "La fecha y hora de fin es obligatoria")
        LocalDateTime fin,

        @NotNull(message = "El número de asistentes es obligatorio")
        @Min(value = 1, message = "Debe haber al menos 1 asistente")
        Integer asistentes,

        List<@Valid @NotNull BookingServiceRequest> servicios) {

    public List<BookingServiceRequest> serviciosOrEmpty() {
        return servicios == null ? List.of() : servicios;
    }
}
