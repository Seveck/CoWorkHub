package com.coworkhub.business.service;

import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;

/**
 * Gestión de reservas.
 */
public interface BookingService {

    /** Crea una reserva con sus servicios adicionales y devuelve el costo calculado (RF-04). */
    BookingResponse create(BookingRequest request);
}
