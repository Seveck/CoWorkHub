package com.coworkhub.presentation.doc;

/**
 * Referencias a las respuestas de error reutilizables que define {@code OpenApiConfig}.
 * Se usan en {@code @ApiResponse(ref = ...)} para no repetir el esquema ni los ejemplos.
 */
public final class ApiErrorResponses {

    private static final String PREFIX = "#/components/responses/";

    public static final String VALIDATION = PREFIX + "Validacion";
    public static final String INVALID_PARAMETER = PREFIX + "ParametroInvalido";
    public static final String UNAUTHORIZED = PREFIX + "NoAutenticado";
    public static final String FORBIDDEN = PREFIX + "AccesoDenegado";
    public static final String NOT_FOUND = PREFIX + "NoEncontrado";
    public static final String DUPLICATE = PREFIX + "Duplicado";
    public static final String IN_USE = PREFIX + "EnUso";
    public static final String BOOKING_RULE = PREFIX + "ReglaReserva";
    public static final String OUTSIDE_SCHEDULE = PREFIX + "FueraDeHorario";
    public static final String TRANSITION = PREFIX + "Transicion";
    public static final String CANCELLATION = PREFIX + "Cancelacion";
    public static final String ONLY_PENDING = PREFIX + "SoloPendiente";
    public static final String INTERNAL = PREFIX + "ErrorInterno";

    private ApiErrorResponses() {
    }
}
