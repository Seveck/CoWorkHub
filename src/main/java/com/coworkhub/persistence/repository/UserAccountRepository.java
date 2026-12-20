package com.coworkhub.persistence.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.coworkhub.persistence.entity.UserAccount;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByUsername(String username);

    /** Cuenta con su miembro (si tiene), para armar el usuario autenticado en una sola consulta. */
    @Query("select u from UserAccount u left join fetch u.member where u.username = :username")
    Optional<UserAccount> findWithMemberByUsername(@Param("username") String username);

    boolean existsByUsername(String username);
}
