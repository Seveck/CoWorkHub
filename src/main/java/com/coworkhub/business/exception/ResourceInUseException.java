package com.coworkhub.business.exception;

/**
 * No se puede eliminar un recurso que está en uso (RN-12).
 */
public class ResourceInUseException extends BusinessRuleException {

    public ResourceInUseException(String message) {
        super(BusinessRule.RN_12, message);
    }
}
