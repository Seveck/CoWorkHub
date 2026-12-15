package com.coworkhub.business.dto;

import java.math.BigDecimal;
import java.util.Set;

import com.coworkhub.persistence.entity.RoomType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o actualizar una sala, con los ids de su equipamiento.
 */
public record RoomRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @NotNull(message = "El tipo es obligatorio (MEETING_ROOM, PRIVATE_OFFICE o DESK)")
        RoomType tipo,

        @NotNull(message = "La capacidad es obligatoria")
        @Min(value = 1, message = "La capacidad debe ser al menos 1")
        Integer capacidad,

        @NotNull(message = "La tarifa por hora es obligatoria")
        @DecimalMin(value = "0.0", message = "La tarifa por hora no puede ser negativa")
        @Digits(integer = 8, fraction = 2, message = "La tarifa admite hasta 8 enteros y 2 decimales")
        BigDecimal tarifaHora,

        @NotNull(message = "Debe indicar si la sala está activa")
        Boolean activa,

        @NotNull(message = "La sede es obligatoria")
        Long sedeId,

        Set<Long> equipamientoIds) {

    public Set<Long> equipamientoIdsOrEmpty() {
        return equipamientoIds == null ? Set.of() : equipamientoIds;
    }
}
