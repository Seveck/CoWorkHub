package com.coworkhub.presentation.error;

/**
 * Códigos de los errores que no corresponden a una regla de negocio.
 */
public final class ErrorCode {

    public static final String VALIDATION = "VALIDACION";
    public static final String INVALID_REQUEST = "SOLICITUD_INVALIDA";
    public static final String UNAUTHORIZED = "NO_AUTENTICADO";
    public static final String FORBIDDEN = "ACCESO_DENEGADO";
    public static final String NOT_FOUND = "NO_ENCONTRADO";
    public static final String METHOD_NOT_ALLOWED = "METODO_NO_PERMITIDO";
    public static final String UNSUPPORTED_MEDIA_TYPE = "TIPO_NO_SOPORTADO";
    public static final String CONCURRENCY = "CONCURRENCIA";
    public static final String INTERNAL = "ERROR_INTERNO";

    private ErrorCode() {
    }
}
