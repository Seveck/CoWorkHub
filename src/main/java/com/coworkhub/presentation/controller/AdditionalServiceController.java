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

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Servicios adicionales", description = "Servicios que se pueden agregar a una reserva, con su precio unitario (RF-01).")
@RestController
@RequestMapping("/api/servicios-adicionales")
public class AdditionalServiceController {

    private static final String REQUEST_EXAMPLE = """
            {
              "nombre": "Refrigerio",
              "precioUnitario": 7000
            }
            """;

    private final AdditionalServiceService additionalServiceService;

    public AdditionalServiceController(AdditionalServiceService additionalServiceService) {
        this.additionalServiceService = additionalServiceService;
    }

    @Operation(summary = "Listar servicios adicionales", description = "Devuelve los servicios adicionales ordenados por nombre.")
    @ApiResponse(responseCode = "200", description = "Lista de servicios adicionales")
    @GetMapping
    public List<AdditionalServiceResponse> findAll() {
        return additionalServiceService.findAll();
    }

    @Operation(summary = "Consultar un servicio adicional por id")
    @ApiResponse(responseCode = "200", description = "Servicio adicional encontrado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @GetMapping("/{id}")
    public AdditionalServiceResponse findById(@PathVariable Long id) {
        return additionalServiceService.findById(id);
    }

    @Operation(summary = "Crear un servicio adicional")
    @ApiResponse(responseCode = "201", description = "Servicio adicional creado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe un servicio con ese nombre (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<AdditionalServiceResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "servicio adicional", value = REQUEST_EXAMPLE))) AdditionalServiceRequest request) {
        AdditionalServiceResponse created = additionalServiceService.create(request);
        return ResponseEntity.created(URI.create("/api/servicios-adicionales/" + created.id())).body(created);
    }

    @Operation(summary = "Actualizar un servicio adicional", description = "Reemplaza todos los datos del servicio adicional.")
    @ApiResponse(responseCode = "200", description = "Servicio adicional actualizado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe un servicio con ese nombre (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public AdditionalServiceResponse update(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "servicio adicional", value = REQUEST_EXAMPLE))) AdditionalServiceRequest request) {
        return additionalServiceService.update(id, request);
    }

    @Operation(summary = "Eliminar un servicio adicional", description = "No se puede eliminar si se usa en reservas (RN-12).")
    @ApiResponse(responseCode = "200", description = "Servicio adicional eliminado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.IN_USE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        additionalServiceService.delete(id);
        return ResponseEntity.ok().build();
    }
}
