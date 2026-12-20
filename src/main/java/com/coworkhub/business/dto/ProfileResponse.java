package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.Role;

/**
 * Datos del usuario que inició sesión. {@code miembroId} es null para ADMIN y RECEPTIONIST.
 */
public record ProfileResponse(String usuario, Role rol, Long miembroId) {
}
