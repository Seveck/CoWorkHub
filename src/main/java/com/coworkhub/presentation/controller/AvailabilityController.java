package com.coworkhub.presentation.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.AvailabilityRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.InvalidRequestException;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;

@Tag(name = "Disponibilidad", description = "Salas libres de una sede en una fecha y un rango horario (RF-03).")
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
    @Operation(summary = "Consultar salas disponibles", description = "Devuelve las salas activas de la sede que no tienen "
            + "reservas PENDING o CONFIRMED que se crucen con el rango. Una reserva que termina a la hora de inicio no se "
            + "cruza. Se puede exigir una capacidad mínima y que la sala tenga todo el equipamiento indicado.")
    @ApiResponse(responseCode = "200", description = "Salas libres, ordenadas por nombre")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.INVALID_PARAMETER)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.OUTSIDE_SCHEDULE)
    @GetMapping
    public List<RoomResponse> findAvailable(
            @Parameter(description = "Id de la sede", example = "1")
            @RequestParam Long sedeId,
            @Parameter(description = "Fecha (yyyy-MM-dd)", example = "2030-06-03")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Parameter(description = "Hora de inicio (HH:mm)", schema = @Schema(type = "string", example = "09:00"))
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @Parameter(description = "Hora de fin (HH:mm)", schema = @Schema(type = "string", example = "11:00"))
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @Parameter(description = "Capacidad mínima de la sala", example = "4")
            @RequestParam(required = false) @Min(value = 1, message = "La capacidad mínima debe ser al menos 1") Integer capacidadMinima,
            @Parameter(description = "Ids del equipamiento que la sala debe tener (todos)", example = "1,3")
            @RequestParam(required = false) Set<Long> equipamientoIds) {
        if (!horaInicio.isBefore(horaFin)) {
            throw new InvalidRequestException("La hora de inicio debe ser anterior a la hora de fin");
        }
        return availabilityService.findAvailableRooms(
                new AvailabilityRequest(sedeId, fecha, horaInicio, horaFin, capacidadMinima, equipamientoIds));
    }
}
