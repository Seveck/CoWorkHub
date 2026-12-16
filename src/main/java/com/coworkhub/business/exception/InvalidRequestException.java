package com.coworkhub.business.exception;

/**
 * La solicitud tiene datos faltantes o incoherentes que no dependen de una regla de negocio.
 * La capa de presentación la traduce a 400.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
