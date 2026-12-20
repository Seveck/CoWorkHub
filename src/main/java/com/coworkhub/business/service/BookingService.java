package com.coworkhub.business.service;

import java.util.List;

import com.coworkhub.business.dto.BookingFilter;
import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.business.dto.CancellationResponse;

/**
 * Gestión de reservas.
 */
public interface BookingService {

    /** Crea una reserva con sus servicios adicionales y devuelve el costo calculado (RF-04). */
    BookingResponse create(BookingRequest request);

    /** Consulta una reserva (RF-05). */
    BookingResponse findById(Long id);

    /** Lista reservas por miembro, por sala y fecha, o por estado (RF-05). */
    List<BookingResponse> findAll(BookingFilter filter);

    /** Agrega un servicio a una reserva PENDING y recalcula su costo (RF-06, RN-10). */
    BookingResponse addService(Long bookingId, BookingServiceRequest request);

    /** Confirma una reserva PENDING (RF-07). */
    BookingResponse confirm(Long id);

    /** Marca como completada una reserva CONFIRMED (RF-09). */
    BookingResponse complete(Long id);

    /** Cancela una reserva aplicando RN-08 y devuelve el cargo (RF-08). */
    CancellationResponse cancel(Long id);

    /** Quita un servicio de una reserva PENDING y recalcula su costo (RF-06, RN-10). */
    BookingResponse removeService(Long bookingId, Long serviceId);

    /** Indica si la reserva pertenece al miembro; si la reserva no existe devuelve false. */
    boolean isOwnedBy(Long bookingId, Long memberId);
}
