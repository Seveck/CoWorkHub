package com.coworkhub.business.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Se violó una regla de negocio.
 */
@ResponseStatus(HttpStatus.CONFLICT)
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
