package com.coworkhub.business.exception;

/**
 * Ya existe un recurso con un valor que debe ser único (RN-11).
 */
public class DuplicateResourceException extends BusinessRuleException {

    public DuplicateResourceException(String message) {
        super(BusinessRule.RN_11, message);
    }
}
