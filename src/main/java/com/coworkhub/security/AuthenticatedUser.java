package com.coworkhub.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.coworkhub.persistence.entity.Role;

/**
 * Usuario autenticado. Para el rol MEMBER lleva el id de su miembro, que se usa para
 * comprobar que solo accede a sus propios datos.
 */
public record AuthenticatedUser(Long accountId, String username, String password, Role role, Long memberId)
        implements UserDetails {

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public String getPassword() {
        return password;
    }

    public boolean isMember() {
        return role == Role.MEMBER;
    }
}
