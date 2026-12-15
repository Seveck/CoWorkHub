package com.coworkhub.business.dto;

import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record LocationResponse(
        Long id,
        String nombre,
        String ciudad,
        String direccion,
        @JsonFormat(pattern = "HH:mm") LocalTime horaApertura,
        @JsonFormat(pattern = "HH:mm") LocalTime horaCierre) {
}
