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

import com.coworkhub.business.dto.EquipmentRequest;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Equipamiento", description = "Catálogo de equipamiento que se puede asignar a las salas (RF-01).")
@RestController
@RequestMapping("/api/equipamientos")
public class EquipmentController {

    private static final String REQUEST_EXAMPLE = """
            {
              "nombre": "Parlantes"
            }
            """;

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @Operation(summary = "Listar equipamientos", description = "Devuelve los equipamientos ordenados por nombre.")
    @ApiResponse(responseCode = "200", description = "Lista de equipamientos")
    @GetMapping
    public List<EquipmentResponse> findAll() {
        return equipmentService.findAll();
    }

    @Operation(summary = "Consultar un equipamiento por id")
    @ApiResponse(responseCode = "200", description = "Equipamiento encontrado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @GetMapping("/{id}")
    public EquipmentResponse findById(@PathVariable Long id) {
        return equipmentService.findById(id);
    }

    @Operation(summary = "Crear un equipamiento")
    @ApiResponse(responseCode = "201", description = "Equipamiento creado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe un equipamiento con ese nombre (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "equipamiento", value = REQUEST_EXAMPLE))) EquipmentRequest request) {
        EquipmentResponse created = equipmentService.create(request);
        return ResponseEntity.created(URI.create("/api/equipamientos/" + created.id())).body(created);
    }

    @Operation(summary = "Actualizar un equipamiento", description = "Reemplaza todos los datos del equipamiento.")
    @ApiResponse(responseCode = "200", description = "Equipamiento actualizado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe un equipamiento con ese nombre (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public EquipmentResponse update(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "equipamiento", value = REQUEST_EXAMPLE))) EquipmentRequest request) {
        return equipmentService.update(id, request);
    }

    @Operation(summary = "Eliminar un equipamiento", description = "No se puede eliminar si lo usa al menos una sala (RN-12).")
    @ApiResponse(responseCode = "200", description = "Equipamiento eliminado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.IN_USE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return ResponseEntity.ok().build();
    }
}
