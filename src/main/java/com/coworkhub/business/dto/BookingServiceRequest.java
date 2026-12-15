package com.coworkhub.business.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Un servicio adicional con su cantidad, al crear una reserva o al agregarlo después.
 */
public record BookingServiceRequest(
        @NotNull(message = "El servicio es obligatorio")
        Long servicioId,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        @Max(value = 1000, message = "La cantidad no puede superar 1000")
        Integer cantidad) {
}
