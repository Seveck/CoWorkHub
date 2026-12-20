package com.coworkhub.business.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;

/** RN-07: horas incluidas del plan, descuento sobre las excedentes y servicios. */
class BookingCostCalculatorTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 6, 4, 9, 0);

    private final BookingCostCalculator calculator = new BookingCostCalculator();

    private static Booking booking(String rate, Member member, int minutes) {
        return TestData.booking(TestData.room(rate, 10), member, START, START.plusMinutes(minutes));
    }

    @Test
    void usesRemainingIncludedHoursAndDiscountsTheOverage() {
        // Plan Básico: 10 h al mes y 5 % de descuento. Ya usó 4 h; reserva 8 h a 30.000 la hora.
        Booking booking = booking("30000", TestData.member(TestData.plan(10, "5.00", 2)), 8 * 60);
        booking.addItem(new BookingItem(new AdditionalService("Café y agua", new BigDecimal("5000")), 2));

        calculator.applyCosts(booking, new BigDecimal("4.00"));

        assertThat(booking.getIncludedHours()).isEqualByComparingTo("6");
        assertThat(booking.getRoomCost()).isEqualByComparingTo("57000"); // 2 h × 30.000 × 0,95
        assertThat(booking.getServicesCost()).isEqualByComparingTo("10000");
        assertThat(booking.getTotalCost()).isEqualByComparingTo("67000");
    }

    @Test
    void chargesEveryHourWhenThePlanHasNoIncludedHours() {
        // Pago por uso: 0 h y sin descuento; 1,5 h a 40.000.
        Booking booking = booking("40000", TestData.member(TestData.plan(0, "0", 4)), 90);

        calculator.applyCosts(booking, BigDecimal.ZERO);

        assertThat(booking.getIncludedHours()).isEqualByComparingTo("0");
        assertThat(booking.getRoomCost()).isEqualByComparingTo("60000");
        assertThat(booking.getTotalCost()).isEqualByComparingTo("60000");
    }

    @Test
    void roomIsFreeWhileTheBookingFitsInTheIncludedHours() {
        Booking booking = booking("45000", TestData.member(TestData.plan(80, "20", 8)), 4 * 60);

        calculator.applyCosts(booking, new BigDecimal("10"));

        assertThat(booking.getIncludedHours()).isEqualByComparingTo("4");
        assertThat(booking.getRoomCost()).isEqualByComparingTo("0");
    }

    @Test
    void neverUsesNegativeAvailableHours() {
        // Ya usó más horas de las incluidas: todo es excedente con 10 % de descuento.
        Booking booking = booking("10000", TestData.member(TestData.plan(10, "10", 4)), 120);

        calculator.applyCosts(booking, new BigDecimal("12"));

        assertThat(booking.getIncludedHours()).isEqualByComparingTo("0");
        assertThat(booking.getRoomCost()).isEqualByComparingTo("18000");
    }

    @Test
    void usedHoursSkipCancellationsThatReturnedTheirHours() {
        Member member = TestData.member(TestData.plan(10, "5", 2));
        Booking completed = booking("30000", member, 120);
        completed.setStatus(BookingStatus.COMPLETED);
        Booking cancelledFree = booking("30000", member, 60);
        cancelledFree.setStatus(BookingStatus.CANCELLED);
        cancelledFree.setHoursReturned(true);
        Booking cancelledWithFee = booking("30000", member, 90);
        cancelledWithFee.setStatus(BookingStatus.CANCELLED);

        assertThat(calculator.usedHours(List.of(completed, cancelledFree, cancelledWithFee))).isEqualByComparingTo("3.5");
    }

    @Test
    void recalculatesServicesWithoutChangingTheRoomCost() {
        Booking booking = booking("30000", TestData.member(TestData.plan(0, "0", 4)), 60);
        calculator.applyCosts(booking, BigDecimal.ZERO);
        booking.addItem(new BookingItem(new AdditionalService("Almuerzo ejecutivo", new BigDecimal("18000")), 3));

        calculator.recalculateServices(booking);

        assertThat(booking.getRoomCost()).isEqualByComparingTo("30000");
        assertThat(booking.getServicesCost()).isEqualByComparingTo("54000");
        assertThat(booking.getTotalCost()).isEqualByComparingTo("84000");
    }
}
