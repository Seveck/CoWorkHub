package com.coworkhub.business.rules;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.coworkhub.business.exception.BusinessRule;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.config.BookingRulesConfig;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.Room;

/**
 * Reglas que se revisan al crear una reserva. Se separan del servicio para poder probarlas
 * con un Clock fijo, sin base de datos.
 */
@Component
public class BookingRulesValidator {

    private final BookingRulesConfig config;
    private final Clock clock;

    public BookingRulesValidator(BookingRulesConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /** RN-02: entre 30 min y 8 h, en múltiplos de 30 min, y empieza y termina el mismo día. */
    public void validateDuration(LocalDateTime start, LocalDateTime end) {
        if (!start.isBefore(end)) {
            throw new BusinessRuleException(BusinessRule.RN_02, "La hora de fin debe ser posterior a la de inicio");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new BusinessRuleException(BusinessRule.RN_02, "La reserva debe empezar y terminar el mismo día");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(config.minDuration()) < 0 || duration.compareTo(config.maxDuration()) > 0) {
            throw new BusinessRuleException(BusinessRule.RN_02, "La reserva debe durar entre "
                    + config.minDuration().toMinutes() + " minutos y " + config.maxDuration().toHours() + " horas");
        }
        if (duration.toSeconds() % config.slot().toSeconds() != 0) {
            throw new BusinessRuleException(BusinessRule.RN_02,
                    "La duración debe ser múltiplo de " + config.slot().toMinutes() + " minutos");
        }
    }

    /** RN-03: dentro del horario de la sede, futura y con al menos 1 h de anticipación. */
    public void validateSchedule(LocalDateTime start, LocalDateTime end, Location location) {
        if (start.toLocalTime().isBefore(location.getOpeningTime())
                || end.toLocalTime().isAfter(location.getClosingTime())) {
            throw new BusinessRuleException(BusinessRule.RN_03, "La reserva debe estar dentro del horario de la sede ("
                    + location.getOpeningTime() + " a " + location.getClosingTime() + ")");
        }
        LocalDateTime now = now();
        if (!start.isAfter(now)) {
            throw new BusinessRuleException(BusinessRule.RN_03, "La reserva debe ser futura");
        }
        if (start.isBefore(now.plus(config.minAdvance()))) {
            throw new BusinessRuleException(BusinessRule.RN_03, "La reserva debe hacerse con al menos "
                    + config.minAdvance().toMinutes() + " minutos de anticipación");
        }
    }

    /** RN-04: la sala debe estar activa y los asistentes no pueden superar su capacidad. */
    public void validateRoom(Room room, int attendees) {
        if (!room.isActive()) {
            throw new BusinessRuleException(BusinessRule.RN_04, "La sala '" + room.getName() + "' no está activa");
        }
        if (attendees > room.getCapacity()) {
            throw new BusinessRuleException(BusinessRule.RN_04, "La sala '" + room.getName()
                    + "' admite como máximo " + room.getCapacity() + " personas");
        }
    }

    /** RN-05: solo reserva un miembro ACTIVE. */
    public void validateMemberActive(Member member) {
        if (!member.isActive()) {
            throw new BusinessRuleException(BusinessRule.RN_05,
                    "El miembro " + member.getFullName() + " está suspendido y no puede reservar");
        }
    }

    /** RN-06: no más reservas activas futuras que las que permite el plan. */
    public void validateActiveBookingsLimit(Member member, long activeFutureBookings) {
        int max = member.getPlan().getMaxActiveBookings();
        if (activeFutureBookings >= max) {
            throw new BusinessRuleException(BusinessRule.RN_06, "El plan " + member.getPlan().getName()
                    + " permite como máximo " + max + " reservas activas futuras");
        }
    }
}
