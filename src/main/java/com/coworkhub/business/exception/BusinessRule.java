package com.coworkhub.business.exception;

/**
 * Reglas de negocio de la especificación. Su código viaja en el cuerpo de error.
 */
public enum BusinessRule {
    RN_01, RN_02, RN_03, RN_04, RN_05, RN_06, RN_07, RN_08, RN_09, RN_10, RN_11, RN_12, RN_13;

    /** Código tal como aparece en la especificación, por ejemplo "RN-01". */
    public String code() {
        return name().replace('_', '-');
    }
}
