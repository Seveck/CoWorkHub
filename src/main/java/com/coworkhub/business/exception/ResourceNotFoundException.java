package com.coworkhub.business.exception;

/**
 * El recurso pedido no existe. La capa de presentación la traduce a 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " con id " + id + " no existe");
    }
}
