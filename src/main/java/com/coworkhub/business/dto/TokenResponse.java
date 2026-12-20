package com.coworkhub.business.dto;

/**
 * Respuesta del inicio de sesión.
 *
 * @param token     JWT para el encabezado {@code Authorization: Bearer <token>}
 * @param tipo      siempre "Bearer"
 * @param expiraEn  segundos de validez del token
 */
public record TokenResponse(String token, String tipo, long expiraEn) {
}
