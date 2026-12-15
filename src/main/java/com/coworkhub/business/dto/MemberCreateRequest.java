package com.coworkhub.business.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos para registrar un miembro junto con su cuenta de usuario (rol MEMBER).
 */
public record MemberCreateRequest(
        @NotBlank(message = "El documento es obligatorio")
        @Pattern(regexp = "\\d{5,20}", message = "El documento debe tener entre 5 y 20 dígitos")
        String documento,

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre completo no puede superar 120 caracteres")
        String nombreCompleto,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 120, message = "El email no puede superar 120 caracteres")
        String email,

        @NotNull(message = "El plan es obligatorio")
        Long planId,

        @NotBlank(message = "El usuario es obligatorio")
        @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}", message = "El usuario debe tener entre 3 y 50 caracteres (letras, números, punto, guion o guion bajo)")
        String usuario,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 72, message = "La contraseña debe tener entre 6 y 72 caracteres")
        String contrasena) {
}
