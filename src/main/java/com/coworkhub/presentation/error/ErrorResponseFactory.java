package com.coworkhub.presentation.error;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Arma el cuerpo de error con el timestamp en UTC (por ejemplo "2030-06-03T13:00:00Z").
 * Usa el reloj UTC y no el reloj de negocio, que es el @Primary.
 */
@Component
public class ErrorResponseFactory {

    private final Clock utcClock;

    public ErrorResponseFactory(@Qualifier("utcClock") Clock utcClock) {
        this.utcClock = utcClock;
    }

    public ErrorResponse create(String message, String code) {
        return new ErrorResponse(message, code, Instant.now(utcClock).truncatedTo(ChronoUnit.SECONDS));
    }
}
