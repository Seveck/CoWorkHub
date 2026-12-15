package com.coworkhub.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;

import jakarta.persistence.LockModeType;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @EntityGraph(attributePaths = {"plan", "userAccount"})
    List<Member> findAllByOrderByFullNameAsc();

    @EntityGraph(attributePaths = {"plan", "userAccount"})
    List<Member> findByStatusOrderByFullNameAsc(MemberStatus status);

    @EntityGraph(attributePaths = {"plan", "userAccount"})
    List<Member> findByFullNameContainingIgnoreCaseOrderByFullNameAsc(String name);

    @EntityGraph(attributePaths = {"plan", "userAccount"})
    List<Member> findByFullNameContainingIgnoreCaseAndStatusOrderByFullNameAsc(String name, MemberStatus status);

    @EntityGraph(attributePaths = {"plan", "userAccount"})
    Optional<Member> findWithDetailsById(Long id);

    /**
     * Bloquea la fila del miembro hasta que termine la transacción, para que dos reservas
     * simultáneas del mismo miembro no superen juntas el máximo de su plan (RN-06).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m join fetch m.plan where m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);

    Optional<Member> findByUserAccountUsername(String username);

    boolean existsByPlanId(Long planId);

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
