package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.MemberStatus;

public record MemberResponse(
        Long id,
        String documento,
        String nombreCompleto,
        String email,
        MemberStatus estado,
        Long planId,
        String planNombre,
        String usuario) {
}
