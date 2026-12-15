package com.coworkhub.business.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o actualizar un plan de membresía.
 */
public record MembershipPlanRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre no puede superar 80 caracteres")
        String nombre,

        @NotNull(message = "Las horas incluidas por mes son obligatorias")
        @Min(value = 0, message = "Las horas incluidas no pueden ser negativas")
        Integer horasIncluidasMes,

        @NotNull(message = "El descuento por horas excedentes es obligatorio")
        @DecimalMin(value = "0.0", message = "El descuento no puede ser negativo")
        @DecimalMax(value = "100.0", message = "El descuento no puede superar el 100 %")
        @Digits(integer = 3, fraction = 2, message = "El descuento admite hasta 2 decimales")
        BigDecimal descuentoExcedente,

        @NotNull(message = "El máximo de reservas activas es obligatorio")
        @Min(value = 1, message = "El máximo de reservas activas debe ser al menos 1")
        Integer maxReservasActivas) {
}
