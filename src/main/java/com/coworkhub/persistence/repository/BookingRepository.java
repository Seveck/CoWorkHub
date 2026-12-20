package com.coworkhub.persistence.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;

import jakarta.persistence.LockModeType;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    Optional<Booking> findWithDetailsById(Long id);

    /**
     * Bloquea la reserva hasta que termine la transacción, para que dos cambios de estado
     * simultáneos (por ejemplo confirmar y cancelar) no se pisen.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b join fetch b.room r join fetch r.location join fetch b.member where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByMemberIdOrderByStartTimeDesc(Long memberId);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByStatusOrderByStartTimeAsc(BookingStatus status);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
            Long roomId, LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByMemberIdAndStatusOrderByStartTimeAsc(Long memberId, BookingStatus status);

    /** Reservas de un miembro que empiezan dentro de un rango (para el consumo del mes). */
    List<Booking> findByMemberIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            Long memberId, LocalDateTime from, LocalDateTime to);

    /** Reservas activas futuras de un miembro (RN-06). */
    long countByMemberIdAndStatusInAndStartTimeAfter(Long memberId, Collection<BookingStatus> statuses, LocalDateTime now);

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);

    boolean existsByIdAndMemberId(Long id, Long memberId);

    /**
     * ¿Hay otra reserva activa en la sala que se cruce con [start, end)?
     * Si una termina justo cuando empieza la otra no se cruzan (RN-01).
     */
    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId
              and b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            """)
    boolean existsOverlap(@Param("roomId") Long roomId,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end,
                          @Param("statuses") Collection<BookingStatus> statuses);
}
