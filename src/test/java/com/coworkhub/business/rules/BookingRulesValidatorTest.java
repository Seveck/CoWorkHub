package com.coworkhub.business.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.coworkhub.business.exception.BusinessRule;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.rules.BookingRulesValidator.CancellationPolicy;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.Room;

/**
 * Reglas RN-02 a RN-09 con la hora fija: lunes 3 de junio de 2030 a las 10:00.
 */
class BookingRulesValidatorTest {

    private static final ZoneId ZONE = ZoneId.of("America/Bogota");
    private static final LocalDateTime NOW = LocalDateTime.of(2030, 6, 3, 10, 0);

    private final BookingRulesValidator validator = new BookingRulesValidator(
            TestData.defaultConfig(), Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));

    private static LocalDateTime at(int day, int hour, int minute) {
        return LocalDateTime.of(2030, 6, day, hour, minute);
    }

    private static void assertRule(Runnable action, BusinessRule rule) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).getRule())
                .isEqualTo(rule);
    }

    @Nested
    class DurationRule {

        @Test
        void acceptsBlocksOf30MinutesBetween30MinutesAnd8Hours() {
            assertThatCode(() -> validator.validateDuration(at(4, 9, 0), at(4, 9, 30))).doesNotThrowAnyException();
            assertThatCode(() -> validator.validateDuration(at(4, 9, 0), at(4, 17, 0))).doesNotThrowAnyException();
        }

        @Test
        void rejects45Minutes() {
            assertRule(() -> validator.validateDuration(at(4, 9, 0), at(4, 9, 45)), BusinessRule.RN_02);
        }

        @Test
        void rejectsLessThan30MinutesAndMoreThan8Hours() {
            assertRule(() -> validator.validateDuration(at(4, 9, 0), at(4, 9, 20)), BusinessRule.RN_02);
            assertRule(() -> validator.validateDuration(at(4, 8, 0), at(4, 16, 30)), BusinessRule.RN_02);
        }

        @Test
        void rejectsEndBeforeStartAndBookingsThatEndTheNextDay() {
            assertRule(() -> validator.validateDuration(at(4, 11, 0), at(4, 10, 0)), BusinessRule.RN_02);
            assertRule(() -> validator.validateDuration(at(4, 22, 0), at(5, 1, 0)), BusinessRule.RN_02);
        }
    }

    @Nested
    class ScheduleRule {

        @Test
        void acceptsBookingInsideOpeningHoursWithOneHourOfAdvance() {
            assertThatCode(() -> validator.validateSchedule(at(3, 11, 0), at(3, 12, 0), TestData.location()))
                    .doesNotThrowAnyException();
            assertThatCode(() -> validator.validateSchedule(at(4, 7, 0), at(4, 20, 0), TestData.location()))
                    .doesNotThrowAnyException();
        }

        @Test
        void rejectsBookingOutsideOpeningHours() {
            assertRule(() -> validator.validateSchedule(at(4, 6, 30), at(4, 8, 0), TestData.location()), BusinessRule.RN_03);
            assertRule(() -> validator.validateSchedule(at(4, 19, 0), at(4, 20, 30), TestData.location()), BusinessRule.RN_03);
        }

        @Test
        void rejectsPastBookingsAndLessThanOneHourOfAdvance() {
            assertRule(() -> validator.validateSchedule(at(3, 9, 0), at(3, 9, 30), TestData.location()), BusinessRule.RN_03);
            assertRule(() -> validator.validateSchedule(at(3, 10, 30), at(3, 11, 30), TestData.location()), BusinessRule.RN_03);
        }
    }

    @Nested
    class RoomAndMember {

        @Test
        void rejectsInactiveRoomAndTooManyAttendees() {
            Room room = TestData.room("40000", 4);
            assertThatCode(() -> validator.validateRoom(room, 4)).doesNotThrowAnyException();
            assertRule(() -> validator.validateRoom(room, 5), BusinessRule.RN_04);
            room.setActive(false);
            assertRule(() -> validator.validateRoom(room, 1), BusinessRule.RN_04);
        }

        @Test
        void rejectsSuspendedMember() {
            Member member = TestData.member(TestData.plan(10, "5", 2));
            assertThatCode(() -> validator.validateMemberActive(member)).doesNotThrowAnyException();
            member.setStatus(MemberStatus.SUSPENDED);
            assertRule(() -> validator.validateMemberActive(member), BusinessRule.RN_05);
        }

        @Test
        void rejectsBookingOverThePlanLimit() {
            Member member = TestData.member(TestData.plan(10, "5", 2));
            assertThatCode(() -> validator.validateActiveBookingsLimit(member, 1)).doesNotThrowAnyException();
            assertRule(() -> validator.validateActiveBookingsLimit(member, 2), BusinessRule.RN_06);
        }
    }

    @Nested
    class CancellationRule {

        private Booking bookingStartingAt(LocalDateTime start) {
            Booking booking = TestData.booking(TestData.room("40000", 10),
                    TestData.member(TestData.plan(10, "5", 2)), start, start.plusHours(2));
            booking.setRoomCost(new BigDecimal("12000.00"));
            return booking;
        }

        @Test
        void freeAndReturnsHoursWith24HoursOrMore() {
            CancellationPolicy at30h = validator.cancellationPolicy(bookingStartingAt(NOW.plusHours(30)));
            CancellationPolicy at24h = validator.cancellationPolicy(bookingStartingAt(NOW.plusHours(24)));
            assertThat(at30h).isEqualTo(new CancellationPolicy(new BigDecimal("0.00"), true));
            assertThat(at24h).isEqualTo(new CancellationPolicy(new BigDecimal("0.00"), true));
        }

        @Test
        void charges50PercentOfRoomCostBetween24And2Hours() {
            CancellationPolicy at5h = validator.cancellationPolicy(bookingStartingAt(NOW.plusHours(5)));
            CancellationPolicy at2h = validator.cancellationPolicy(bookingStartingAt(NOW.plusHours(2)));
            assertThat(at5h).isEqualTo(new CancellationPolicy(new BigDecimal("6000.00"), false));
            assertThat(at2h.fee()).isEqualByComparingTo("6000");
            assertThat(validator.cancellationPolicy(bookingStartingAt(NOW.plusHours(24).minusMinutes(1))).returnHours())
                    .isFalse();
        }

        @Test
        void rejectsWithLessThan2HoursOrOnceStarted() {
            assertRule(() -> validator.cancellationPolicy(bookingStartingAt(NOW.plusHours(1))), BusinessRule.RN_08);
            assertRule(() -> validator.cancellationPolicy(bookingStartingAt(NOW)), BusinessRule.RN_08);
            assertRule(() -> validator.cancellationPolicy(bookingStartingAt(NOW.minusHours(1))), BusinessRule.RN_08);
        }
    }

    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
            "PENDING, CONFIRMED, true",
            "PENDING, CANCELLED, true",
            "PENDING, COMPLETED, false",
            "CONFIRMED, COMPLETED, true",
            "CONFIRMED, CANCELLED, true",
            "CONFIRMED, PENDING, false",
            "CANCELLED, CONFIRMED, false",
            "CANCELLED, CANCELLED, false",
            "COMPLETED, CANCELLED, false",
    })
    void appliesStateTransitions(BookingStatus current, BookingStatus next, boolean allowed) {
        Booking booking = TestData.booking(TestData.room("40000", 10),
                TestData.member(TestData.plan(10, "5", 2)), at(4, 9, 0), at(4, 10, 0));
        booking.setStatus(current);
        if (allowed) {
            assertThatCode(() -> validator.validateTransition(booking, next)).doesNotThrowAnyException();
        } else {
            assertRule(() -> validator.validateTransition(booking, next), BusinessRule.RN_09);
        }
    }
}
