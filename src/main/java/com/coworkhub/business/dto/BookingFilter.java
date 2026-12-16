package com.coworkhub.business.dto;

import java.time.LocalDate;

import com.coworkhub.persistence.entity.BookingStatus;

/**
 * Filtro para listar reservas (RF-05). Se usa uno solo: por miembro, por sala y fecha, o por estado.
 */
public record BookingFilter(Long miembroId, Long salaId, LocalDate fecha, BookingStatus estado) {

    public boolean byMember() {
        return miembroId != null && salaId == null && fecha == null && estado == null;
    }

    public boolean byRoomAndDate() {
        return salaId != null && fecha != null && miembroId == null && estado == null;
    }

    public boolean byStatus() {
        return estado != null && miembroId == null && salaId == null && fecha == null;
    }
}
