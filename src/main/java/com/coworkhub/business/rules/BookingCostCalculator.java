package com.coworkhub.business.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

import org.springframework.stereotype.Component;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;
import com.coworkhub.persistence.entity.MembershipPlan;

/**
 * Cálculo del costo de una reserva (RN-07).
 * <ul>
 *   <li>Las horas que el plan incluye en el mes no se cobran.</li>
 *   <li>Las excedentes valen hourlyRate × (1 − overageDiscount).</li>
 *   <li>Los servicios suman quantity × appliedUnitPrice (el precio vigente al agregarlos).</li>
 * </ul>
 */
@Component
public class BookingCostCalculator {

    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    /** Duración de la reserva en horas, con 2 decimales (por ejemplo 1.50). */
    public BigDecimal hoursOf(Booking booking) {
        return BigDecimal.valueOf(booking.duration().toMinutes())
                .divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
    }

    /** Horas del plan que ya consumen las reservas dadas (sin contar las canceladas con devolución). */
    public BigDecimal usedHours(Collection<Booking> bookings) {
        return bookings.stream()
                .filter(Booking::consumesPlanHours)
                .map(this::hoursOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calcula el costo de una reserva nueva.
     *
     * @param booking            la reserva, con sala, miembro y servicios
     * @param usedHoursThisMonth horas del plan que el miembro ya usó en el mes de la reserva
     */
    public void applyCosts(Booking booking, BigDecimal usedHoursThisMonth) {
        MembershipPlan plan = booking.getMember().getPlan();
        BigDecimal hours = hoursOf(booking);
        BigDecimal available = BigDecimal.valueOf(plan.getIncludedHoursPerMonth())
                .subtract(usedHoursThisMonth)
                .max(BigDecimal.ZERO);
        BigDecimal includedHours = hours.min(available);
        BigDecimal overageHours = hours.subtract(includedHours);

        BigDecimal discountFactor = BigDecimal.ONE.subtract(plan.getOverageDiscount().divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP));
        BigDecimal roomCost = booking.getRoom().getHourlyRate()
                .multiply(discountFactor)
                .multiply(overageHours)
                .setScale(2, RoundingMode.HALF_UP);

        booking.setIncludedHours(includedHours);
        booking.setRoomCost(roomCost);
        recalculateServices(booking);
    }

    /** Recalcula el costo de los servicios y el total, sin tocar el costo de la sala. */
    public void recalculateServices(Booking booking) {
        BigDecimal servicesCost = booking.getItems().stream()
                .map(BookingItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        booking.setServicesCost(servicesCost);
        booking.setTotalCost(booking.getRoomCost().add(servicesCost));
    }
}
