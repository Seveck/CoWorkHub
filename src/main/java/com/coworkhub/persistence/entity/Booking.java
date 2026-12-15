package com.coworkhub.persistence.entity;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Reserva de una sala a nombre de un miembro.
 */
@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "idx_bookings_room_time", columnList = "room_id, start_time, end_time"),
        @Index(name = "idx_bookings_member_time", columnList = "member_id, start_time")
})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(nullable = false)
    private Integer attendees;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "room_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal roomCost = BigDecimal.ZERO;

    @Column(name = "services_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal servicesCost = BigDecimal.ZERO;

    @Column(name = "total_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost = BigDecimal.ZERO;

    @Column(name = "cancellation_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal cancellationFee = BigDecimal.ZERO;

    /** Horas de la reserva que quedaron cubiertas por el plan del miembro. */
    @Column(name = "included_hours", nullable = false, precision = 6, scale = 2)
    private BigDecimal includedHours = BigDecimal.ZERO;

    /** Si la reserva se canceló con anticipación suficiente y sus horas volvieron al plan (RN-08). */
    @Column(name = "hours_returned", nullable = false)
    private boolean hoursReturned = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @OneToMany(mappedBy = "booking", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingItem> items = new ArrayList<>();

    protected Booking() {
    }

    public Booking(Room room, Member member, LocalDateTime startTime, LocalDateTime endTime, Integer attendees, LocalDateTime createdAt) {
        this.room = room;
        this.member = member;
        this.startTime = startTime;
        this.endTime = endTime;
        this.attendees = attendees;
        this.createdAt = createdAt;
    }

    public void addItem(BookingItem item) {
        items.add(item);
        item.setBooking(this);
    }

    public void removeItem(BookingItem item) {
        items.remove(item);
        item.setBooking(null);
    }

    public Optional<BookingItem> findItemByServiceId(Long serviceId) {
        return items.stream()
                .filter(item -> item.getService().getId().equals(serviceId))
                .findFirst();
    }

    public Duration duration() {
        return Duration.between(startTime, endTime);
    }

    /**
     * Si la reserva descuenta horas del plan del miembro: todas menos las canceladas
     * a tiempo, cuyas horas se devolvieron (RN-08).
     */
    public boolean consumesPlanHours() {
        return status != BookingStatus.CANCELLED || !hoursReturned;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public Integer getAttendees() {
        return attendees;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public BigDecimal getRoomCost() {
        return roomCost;
    }

    public void setRoomCost(BigDecimal roomCost) {
        this.roomCost = roomCost;
    }

    public BigDecimal getServicesCost() {
        return servicesCost;
    }

    public void setServicesCost(BigDecimal servicesCost) {
        this.servicesCost = servicesCost;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost;
    }

    public BigDecimal getCancellationFee() {
        return cancellationFee;
    }

    public void setCancellationFee(BigDecimal cancellationFee) {
        this.cancellationFee = cancellationFee;
    }

    public BigDecimal getIncludedHours() {
        return includedHours;
    }

    public void setIncludedHours(BigDecimal includedHours) {
        this.includedHours = includedHours;
    }

    public boolean isHoursReturned() {
        return hoursReturned;
    }

    public void setHoursReturned(boolean hoursReturned) {
        this.hoursReturned = hoursReturned;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Room getRoom() {
        return room;
    }

    public Member getMember() {
        return member;
    }

    public List<BookingItem> getItems() {
        return items;
    }
}
