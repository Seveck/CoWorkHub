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
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.LocationRequest;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Sedes", description = "Sedes de la red de coworking y su horario de atención (RF-01).")
@RestController
@RequestMapping("/api/sedes")
public class LocationController {

    private static final String REQUEST_EXAMPLE = """
            {
              "nombre": "CoWorkHub Norte",
              "ciudad": "Bogotá",
              "direccion": "Calle 116 # 15-20",
              "horaApertura": "07:00",
              "horaCierre": "19:00"
            }
            """;

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @Operation(summary = "Listar sedes", description = "Devuelve las sedes ordenadas por nombre.")
    @ApiResponse(responseCode = "200", description = "Lista de sedes")
    @GetMapping
    public List<LocationResponse> findAll() {
        return locationService.findAll();
    }

    @Operation(summary = "Consultar una sede por id")
    @ApiResponse(responseCode = "200", description = "Sede encontrada")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @GetMapping("/{id}")
    public LocationResponse findById(@PathVariable Long id) {
        return locationService.findById(id);
    }

    @Operation(summary = "Crear una sede")
    @ApiResponse(responseCode = "201", description = "Sede creada")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<LocationResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "sede", value = REQUEST_EXAMPLE))) LocationRequest request) {
        LocationResponse created = locationService.create(request);
        return ResponseEntity.created(URI.create("/api/sedes/" + created.id())).body(created);
    }

    @Operation(summary = "Actualizar una sede", description = "Reemplaza todos los datos de la sede.")
    @ApiResponse(responseCode = "200", description = "Sede actualizada")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public LocationResponse update(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "sede", value = REQUEST_EXAMPLE))) LocationRequest request) {
        return locationService.update(id, request);
    }

    @Operation(summary = "Eliminar una sede", description = "No se puede eliminar si tiene salas (RN-12).")
    @ApiResponse(responseCode = "200", description = "Sede eliminada")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.IN_USE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        locationService.delete(id);
        return ResponseEntity.ok().build();
    }
}
