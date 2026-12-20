package com.coworkhub.presentation.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Salas", description = "Salas, oficinas privadas y escritorios de cada sede, con su capacidad, tarifa y equipamiento (RF-01).")
@RestController
@RequestMapping("/api/salas")
public class RoomController {

    private static final String REQUEST_EXAMPLE = """
            {
              "nombre": "Sala Orinoco",
              "tipo": "MEETING_ROOM",
              "capacidad": 6,
              "tarifaHora": 32000,
              "activa": true,
              "sedeId": 1,
              "equipamientoIds": [1, 2]
            }
            """;

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @Operation(summary = "Listar salas", description = "Devuelve las salas ordenadas por nombre. Con sedeId devuelve solo las de esa sede.")
    @ApiResponse(responseCode = "200", description = "Lista de salas")
    @GetMapping
    public List<RoomResponse> findAll(
            @Parameter(description = "Id de la sede para filtrar", example = "1")
            @RequestParam(name = "sedeId", required = false) Long sedeId) {
        return roomService.findAll(sedeId);
    }

    @Operation(summary = "Consultar una sala por id")
    @ApiResponse(responseCode = "200", description = "Sala encontrada")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @GetMapping("/{id}")
    public RoomResponse findById(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @Operation(summary = "Crear una sala")
    @ApiResponse(responseCode = "201", description = "Sala creada")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND, description = "La sede o algún equipamiento no existe")
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe una sala con ese nombre en la sede (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "sala", value = REQUEST_EXAMPLE))) RoomRequest request) {
        RoomResponse created = roomService.create(request);
        return ResponseEntity.created(URI.create("/api/salas/" + created.id())).body(created);
    }

    @Operation(summary = "Actualizar una sala", description = "Reemplaza todos los datos de la sala.")
    @ApiResponse(responseCode = "200", description = "Sala actualizada")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe una sala con ese nombre en la sede (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "sala", value = REQUEST_EXAMPLE))) RoomRequest request) {
        return roomService.update(id, request);
    }

    @Operation(summary = "Eliminar una sala", description = "No se puede eliminar si tiene reservas (RN-12).")
    @ApiResponse(responseCode = "200", description = "Sala eliminada")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.IN_USE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return ResponseEntity.ok().build();
    }
}
