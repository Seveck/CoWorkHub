package com.coworkhub.presentation.error;

import java.time.Instant;

/**
 * Cuerpo único de todas las respuestas de error.
 *
 * @param error     mensaje legible
 * @param codigo    regla violada (por ejemplo "RN-01") o tipo de error (por ejemplo "VALIDACION")
 * @param timestamp momento del error en UTC
 */
public record ErrorResponse(String error, String codigo, Instant timestamp) {
}
