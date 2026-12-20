package com.coworkhub.presentation.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.BookingFilter;
import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.business.dto.CancellationResponse;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.presentation.doc.ApiErrorResponses;
import com.coworkhub.security.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Reservas", description = "Reservas de salas: creación con cálculo de costo, consultas, servicios "
        + "adicionales y cambios de estado (RF-04 a RF-09).")
@RestController
@RequestMapping("/api/reservas")
public class BookingController {

    private static final String BOOKING_EXAMPLE = """
            {
              "salaId": 2,
              "miembroId": 1,
              "inicio": "2030-06-03T09:00:00",
              "fin": "2030-06-03T11:00:00",
              "asistentes": 3,
              "servicios": [
                { "servicioId": 1, "cantidad": 3 }
              ]
            }
            """;

    private static final String SERVICE_EXAMPLE = """
            {
              "servicioId": 4,
              "cantidad": 1
            }
            """;

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Operation(summary = "Crear una reserva", description = """
            Crea la reserva en estado PENDING y devuelve el costo calculado (RN-07): primero se usan las horas \
            incluidas que le quedan al miembro en el mes; las horas excedentes se cobran a la tarifa de la sala con \
            el descuento del plan, y se suman los servicios. Valida RN-01 a RN-06; si dos solicitudes piden la misma \
            sala al mismo tiempo, solo una se crea. ADMIN y RECEPTIONIST indican el miembroId; un MEMBER reserva \
            siempre a su nombre y puede omitirlo.""")
    @ApiResponse(responseCode = "201", description = "Reserva creada con su costo")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.BOOKING_RULE)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.canBookFor(authentication, #request.miembroId()))")
    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "reserva", value = BOOKING_EXAMPLE))) BookingRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user) {
        // El miembro siempre reserva a su nombre; puede omitir miembroId.
        BookingRequest effective = user.isMember() ? request.withMiembroId(user.memberId()) : request;
        BookingResponse created = bookingService.create(effective);
        return ResponseEntity.created(URI.create("/api/reservas/" + created.id())).body(created);
    }

    @Operation(summary = "Consultar una reserva por id")
    @ApiResponse(responseCode = "200", description = "Reserva encontrada, con sus servicios y costos")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.ownsBooking(authentication, #id))")
    @GetMapping("/{id}")
    public BookingResponse findById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    /**
     * Lista con un solo filtro: ?miembroId= · ?salaId=&fecha= · ?estado=
     */
    @Operation(summary = "Listar reservas", description = """
            Usa exactamente uno de estos filtros: `miembroId` (más recientes primero), `salaId` junto con `fecha` \
            (las de ese día) o `estado`.""")
    @ApiResponse(responseCode = "200", description = "Reservas que cumplen el filtro")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.INVALID_PARAMETER)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and #salaId == null and #fecha == null and #estado == null and @access.isSelf(authentication, #miembroId))")
    @GetMapping
    public List<BookingResponse> findAll(
            @Parameter(description = "Reservas de un miembro", example = "1")
            @RequestParam(required = false) Long miembroId,
            @Parameter(description = "Reservas de una sala (requiere fecha)", example = "1")
            @RequestParam(required = false) Long salaId,
            @Parameter(description = "Día de las reservas de la sala (yyyy-MM-dd)", example = "2030-06-03")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Parameter(description = "Reservas en un estado", example = "PENDING")
            @RequestParam(required = false) BookingStatus estado) {
        return bookingService.findAll(new BookingFilter(miembroId, salaId, fecha, estado));
    }

    @Operation(summary = "Confirmar una reserva", description = "Pasa la reserva de PENDING a CONFIRMED (RN-09).")
    @ApiResponse(responseCode = "200", description = "Reserva confirmada")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.TRANSITION)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PostMapping("/{id}/confirmar")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @Operation(summary = "Completar una reserva", description = "Pasa la reserva de CONFIRMED a COMPLETED (RN-09).")
    @ApiResponse(responseCode = "200", description = "Reserva completada")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.TRANSITION)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PostMapping("/{id}/completar")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(id);
    }

    @Operation(summary = "Cancelar una reserva", description = """
            Aplica la política de cancelación (RN-08): con 24 h o más de anticipación no hay cargo y se devuelven \
            las horas del plan; entre 24 h y 2 h se cobra el 50 % del costo de la sala; con menos de 2 h, o si ya \
            empezó, no se puede cancelar. Solo se cancelan reservas PENDING o CONFIRMED.""")
    @ApiResponse(responseCode = "200", description = "Reserva cancelada, con el cargo aplicado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.CANCELLATION)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.ownsBooking(authentication, #id))")
    @PostMapping("/{id}/cancelar")
    public CancellationResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @Operation(summary = "Agregar un servicio a una reserva", description = """
            Solo en reservas PENDING (RN-10). Si el servicio ya estaba, se suma la cantidad. Devuelve la reserva \
            con el costo recalculado.""")
    @ApiResponse(responseCode = "200", description = "Reserva con el costo recalculado")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.ONLY_PENDING)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.ownsBooking(authentication, #id))")
    @PostMapping("/{id}/servicios")
    public BookingResponse addService(@PathVariable Long id, @Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "servicio", value = SERVICE_EXAMPLE))) BookingServiceRequest request) {
        return bookingService.addService(id, request);
    }

    @Operation(summary = "Quitar un servicio de una reserva", description = "Solo en reservas PENDING (RN-10). "
            + "Devuelve la reserva con el costo recalculado.")
    @ApiResponse(responseCode = "200", description = "Reserva con el costo recalculado")
    @ApiResponse(responseCode = "404", ref = ApiErrorResponses.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = ApiErrorResponses.ONLY_PENDING)
    @ApiResponse(responseCode = "403", ref = ApiErrorResponses.FORBIDDEN)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or (hasRole('MEMBER') and @access.ownsBooking(authentication, #id))")
    @DeleteMapping("/{id}/servicios/{servicioId}")
    public BookingResponse removeService(@PathVariable Long id, @PathVariable Long servicioId) {
        return bookingService.removeService(id, servicioId);
    }
}
