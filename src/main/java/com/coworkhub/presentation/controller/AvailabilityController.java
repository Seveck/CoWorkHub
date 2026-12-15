package com.coworkhub.presentation.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.coworkhub.business.dto.AvailabilityRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.service.AvailabilityService;

import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/disponibilidad")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    /**
     * Salas activas de una sede que están libres en la fecha y el rango horario pedidos.
     * Ejemplo: /api/disponibilidad?sedeId=1&fecha=2030-06-03&horaInicio=09:00&horaFin=11:00&capacidadMinima=4&equipamientoIds=1,3
     */
    @GetMapping
    public List<RoomResponse> findAvailable(
            @RequestParam Long sedeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @RequestParam(required = false) @Min(value = 1, message = "La capacidad mínima debe ser al menos 1") Integer capacidadMinima,
            @RequestParam(required = false) Set<Long> equipamientoIds) {
        if (!horaInicio.isBefore(horaFin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de inicio debe ser anterior a la hora de fin");
        }
        return availabilityService.findAvailableRooms(
                new AvailabilityRequest(sedeId, fecha, horaInicio, horaFin, capacidadMinima, equipamientoIds));
    }
}
