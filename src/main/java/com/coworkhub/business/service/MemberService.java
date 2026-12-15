package com.coworkhub.business.service;

import java.util.List;

import com.coworkhub.business.dto.MemberCreateRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.persistence.entity.MemberStatus;

/**
 * Gestión de miembros (RF-02).
 */
public interface MemberService {

    /** Lista los miembros; nombre y estado son filtros opcionales. */
    List<MemberResponse> findAll(String name, MemberStatus status);

    MemberResponse findById(Long id);

    /** Registra el miembro y su cuenta de usuario con rol MEMBER, en una sola transacción. */
    MemberResponse create(MemberCreateRequest request);

    MemberResponse update(Long id, MemberUpdateRequest request);

    MemberResponse suspend(Long id);

    MemberResponse activate(Long id);

    void delete(Long id);
}
