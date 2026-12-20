package com.coworkhub.presentation.controller;

import java.net.URI;
import java.time.YearMonth;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.ConsumptionResponse;
import com.coworkhub.business.dto.MemberCreateRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Miembros", description = "Miembros de la red, su usuario de acceso, su plan y su consumo mensual (RF-02, RF-10).")
@RestController
@RequestMapping("/api/miembros")
public class MemberController {

    private static final String CREATE_EXAMPLE = """
            {
              "documento": "1098765432",
              "nombreCompleto": "Valentina Rojas",
              "email": "valentina.rojas@example.com",
              "planId": 2,
              "usuario": "valentina",
              "contrasena": "valentina123"
            }
            """;

    private static final String UPDATE_EXAMPLE = """
            {
              "nombreCompleto": "Valentina Rojas Díaz",
              "email": "valentina.rojas@example.com",
              "planId": 3
            }
            """;

    private final MemberService memberService;
    private final ConsumptionService consumptionService;

    public MemberController(MemberService memberService, ConsumptionService consumptionService) {
        this.memberService = memberService;
        this.consumptionService = consumptionService;
    }

    @Operation(summary = "Listar miembros", description = "Devuelve los miembros ordenados por nombre. "
            + "Se puede filtrar por parte del nombre (sin distinguir mayúsculas) y por estado.")
    @ApiResponse(responseCode = "200", description = "Lista de miembros")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.INVALID_PARAMETER)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @GetMapping
    public List<MemberResponse> findAll(
            @Parameter(description = "Parte del nombre completo", example = "gómez")
            @RequestParam(name = "nombre", required = false) String nombre,
            @Parameter(description = "Estado del miembro", example = "SUSPENDED")
            @RequestParam(name = "estado", required = false) MemberStatus estado) {
        return memberService.findAll(nombre, estado);
    }

    @Operation(summary = "Consultar un miembro por id")
    @ApiResponse(responseCode = "200", description = "Miembro encontrado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.isSelf(authentication, #id))")
    @GetMapping("/{id}")
    public MemberResponse findById(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @Operation(summary = "Registrar un miembro", description = "Crea el miembro en estado ACTIVE junto con su usuario "
            + "de rol MEMBER. La contraseña se guarda cifrada con BCrypt.")
    @ApiResponse(responseCode = "201", description = "Miembro registrado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PostMapping
    public ResponseEntity<MemberResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "miembro", value = CREATE_EXAMPLE))) MemberCreateRequest request) {
        MemberResponse created = memberService.create(request);
        return ResponseEntity.created(URI.create("/api/miembros/" + created.id())).body(created);
    }

    @Operation(summary = "Actualizar un miembro", description = "Cambia el nombre, el email y el plan. "
            + "El documento y el usuario no se modifican.")
    @ApiResponse(responseCode = "200", description = "Miembro actualizado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.DUPLICATE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PutMapping("/{id}")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "miembro", value = UPDATE_EXAMPLE))) MemberUpdateRequest request) {
        return memberService.update(id, request);
    }

    @Operation(summary = "Suspender un miembro", description = "Un miembro suspendido no puede hacer reservas nuevas (RN-05).")
    @ApiResponse(responseCode = "200", description = "Miembro suspendido")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PatchMapping("/{id}/suspender")
    public MemberResponse suspend(@PathVariable Long id) {
        return memberService.suspend(id);
    }

    @Operation(summary = "Reactivar un miembro")
    @ApiResponse(responseCode = "200", description = "Miembro activo")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PatchMapping("/{id}/activar")
    public MemberResponse activate(@PathVariable Long id) {
        return memberService.activate(id);
    }

    @Operation(summary = "Consumo mensual del miembro", description = "Horas incluidas en el plan, usadas, restantes "
            + "y excedentes en el mes indicado. Sin mes, usa el mes actual. Las reservas canceladas cuyas horas se "
            + "devolvieron no cuentan.")
    @ApiResponse(responseCode = "200", description = "Consumo del mes")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.INVALID_PARAMETER)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.isSelf(authentication, #id))")
    @GetMapping("/{id}/consumo")
    public ConsumptionResponse consumption(@PathVariable Long id,
                                           @Parameter(description = "Mes en formato yyyy-MM",
                                                   schema = @Schema(type = "string", pattern = "^\\d{4}-\\d{2}$", example = "2026-12"))
                                           @RequestParam(name = "mes", required = false)
                                           @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes) {
        return consumptionService.monthlyConsumption(id, mes);
    }

    @Operation(summary = "Eliminar un miembro", description = "Elimina también su usuario. No se puede eliminar si "
            + "tiene reservas (RN-12); en ese caso se recomienda suspenderlo.")
    @ApiResponse(responseCode = "200", description = "Miembro eliminado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.IN_USE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        memberService.delete(id);
        return ResponseEntity.ok().build();
    }
}
