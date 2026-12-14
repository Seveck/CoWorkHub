package com.coworkhub.persistence.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Detalle de una reserva: un servicio adicional con su cantidad y el precio vigente al agregarlo.
 */
@Entity
@Table(name = "booking_items", uniqueConstraints = @UniqueConstraint(name = "uk_booking_items_booking_service", columnNames = {"booking_id", "service_id"}))
public class BookingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer quantity;

    /** Precio unitario del servicio en el momento de agregarlo (RN-07). */
    @Column(name = "applied_unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal appliedUnitPrice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private AdditionalService service;

    protected BookingItem() {
    }

    public BookingItem(AdditionalService service, Integer quantity) {
        this.service = service;
        this.quantity = quantity;
        this.appliedUnitPrice = service.getUnitPrice();
    }

    public BigDecimal subtotal() {
        return appliedUnitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() {
        return id;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAppliedUnitPrice() {
        return appliedUnitPrice;
    }

    public void setAppliedUnitPrice(BigDecimal appliedUnitPrice) {
        this.appliedUnitPrice = appliedUnitPrice;
    }

    public Booking getBooking() {
        return booking;
    }

    void setBooking(Booking booking) {
        this.booking = booking;
    }

    public AdditionalService getService() {
        return service;
    }
}
