package com.coworkhub.business.mapper;

import java.util.Comparator;
import java.util.List;

import com.coworkhub.business.dto.BookingItemResponse;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;

public final class BookingMapper {

    private BookingMapper() {
    }

    public static BookingResponse toResponse(Booking booking) {
        List<BookingItemResponse> items = booking.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getService().getName()))
                .map(BookingMapper::toResponse)
                .toList();
        return new BookingResponse(
                booking.getId(),
                booking.getRoom().getId(),
                booking.getRoom().getName(),
                booking.getRoom().getLocation().getId(),
                booking.getRoom().getLocation().getName(),
                booking.getMember().getId(),
                booking.getMember().getFullName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getAttendees(),
                booking.getStatus(),
                booking.getIncludedHours(),
                booking.getRoomCost(),
                booking.getServicesCost(),
                booking.getTotalCost(),
                booking.getCancellationFee(),
                items);
    }

    public static BookingItemResponse toResponse(BookingItem item) {
        return new BookingItemResponse(
                item.getService().getId(),
                item.getService().getName(),
                item.getQuantity(),
                item.getAppliedUnitPrice(),
                item.subtotal());
    }
}
