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

import com.coworkhub.business.dto.MembershipPlanRequest;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.service.MembershipPlanService;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Planes", description = "Planes de membresía: horas incluidas por mes, descuento sobre las horas excedentes y máximo de reservas activas (RF-01).")
@RestController
@RequestMapping("/api/planes")
public class MembershipPlanController {

    private static final String REQUEST_EXAMPLE = """
            {
              "nombre": "Estudiante",
              "horasIncluidasMes": 5,
              "descuentoExcedente": 15,
              "maxReservasActivas": 2
            }
            """;

    private final MembershipPlanService planService;

    public MembershipPlanController(MembershipPlanService planService) {
        this.planService = planService;
    }

    @Operation(summary = "Listar planes", description = "Devuelve los planes ordenados por nombre.")
    @ApiResponse(responseCode = "200", description = "Lista de planes")
    @GetMapping
    public List<MembershipPlanResponse> findAll() {
        return planService.findAll();
    }

    @Operation(summary = "Consultar un plan por id")
    @ApiResponse(responseCode = "200", description = "Plan encontrado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @GetMapping("/{id}")
    public MembershipPlanResponse findById(@PathVariable Long id) {
        return planService.findById(id);
    }

    @Operation(summary = "Crear un plan")
    @ApiResponse(responseCode = "201", description = "Plan creado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe un plan con ese nombre (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<MembershipPlanResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "plan", value = REQUEST_EXAMPLE))) MembershipPlanRequest request) {
        MembershipPlanResponse created = planService.create(request);
        return ResponseEntity.created(URI.create("/api/planes/" + created.id())).body(created);
    }

    @Operation(summary = "Actualizar un plan", description = "Reemplaza todos los datos del plan.")
    @ApiResponse(responseCode = "200", description = "Plan actualizado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE, description = "Ya existe un plan con ese nombre (RN-11)")
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public MembershipPlanResponse update(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "plan", value = REQUEST_EXAMPLE))) MembershipPlanRequest request) {
        return planService.update(id, request);
    }

    @Operation(summary = "Eliminar un plan", description = "No se puede eliminar si tiene miembros (RN-12).")
    @ApiResponse(responseCode = "200", description = "Plan eliminado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.IN_USE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        planService.delete(id);
        return ResponseEntity.ok().build();
    }
}
