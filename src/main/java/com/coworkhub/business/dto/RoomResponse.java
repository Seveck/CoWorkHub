package com.coworkhub.business.dto;

import java.math.BigDecimal;
import java.util.List;

import com.coworkhub.persistence.entity.RoomType;

public record RoomResponse(
        Long id,
        String nombre,
        RoomType tipo,
        Integer capacidad,
        BigDecimal tarifaHora,
        boolean activa,
        Long sedeId,
        String sedeNombre,
        List<EquipmentResponse> equipamiento) {
}
