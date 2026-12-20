package com.coworkhub.business.rules;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.test.util.ReflectionTestUtils;

import com.coworkhub.config.BookingRulesConfig;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomType;

/** Objetos de prueba sin base de datos. */
final class TestData {

    private TestData() {
    }

    /** Configuración con los mismos valores de application.properties. */
    static BookingRulesConfig defaultConfig() {
        BookingRulesConfig config = new BookingRulesConfig();
        ReflectionTestUtils.setField(config, "slotMinutes", 30);
        ReflectionTestUtils.setField(config, "minDurationMinutes", 30);
        ReflectionTestUtils.setField(config, "maxDurationMinutes", 480);
        ReflectionTestUtils.setField(config, "minAdvanceMinutes", 60);
        ReflectionTestUtils.setField(config, "freeCancellationHours", 24);
        ReflectionTestUtils.setField(config, "minCancellationHours", 2);
        ReflectionTestUtils.setField(config, "cancellationFeePercent", 50);
        ReflectionTestUtils.invokeMethod(config, "validate");
        return config;
    }

    static Location location() {
        return new Location("CoWorkHub Centro", "Bogotá", "Carrera 7 # 32-16", LocalTime.of(7, 0), LocalTime.of(20, 0));
    }

    static Room room(String rate, int capacity) {
        return new Room("Sala Andes", RoomType.MEETING_ROOM, capacity, new BigDecimal(rate), true, location());
    }

    static MembershipPlan plan(int includedHours, String discount, int maxActive) {
        return new MembershipPlan("Plan", includedHours, new BigDecimal(discount), maxActive);
    }

    static Member member(MembershipPlan plan) {
        return new Member("1012345678", "Ana Gómez", "ana@correo.com", plan);
    }

    static Booking booking(Room room, Member member, LocalDateTime start, LocalDateTime end) {
        return new Booking(room, member, start, end, 2, start.minusDays(1));
    }
}
