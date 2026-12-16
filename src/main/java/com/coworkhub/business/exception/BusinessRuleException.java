package com.coworkhub.business.exception;

/**
 * Se violó una regla de negocio. La capa de presentación la traduce a 409
 * con el código de la regla (por ejemplo "RN-01").
 */
public class BusinessRuleException extends RuntimeException {

    private final BusinessRule rule;

    public BusinessRuleException(BusinessRule rule, String message) {
        super(message);
        this.rule = rule;
    }

    public BusinessRule getRule() {
        return rule;
    }
}
