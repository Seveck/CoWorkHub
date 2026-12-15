package com.coworkhub.business.mapper;

import java.util.Comparator;
import java.util.List;

import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Room;

/**
 * Convierte las entidades de catálogo en DTO de salida. Las entidades nunca salen de la capa de negocio.
 */
public final class CatalogMapper {

    private CatalogMapper() {
    }

    public static LocationResponse toResponse(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getName(),
                location.getCity(),
                location.getAddress(),
                location.getOpeningTime(),
                location.getClosingTime());
    }

    public static EquipmentResponse toResponse(Equipment equipment) {
        return new EquipmentResponse(equipment.getId(), equipment.getName());
    }

    public static AdditionalServiceResponse toResponse(AdditionalService service) {
        return new AdditionalServiceResponse(service.getId(), service.getName(), service.getUnitPrice());
    }

    public static MembershipPlanResponse toResponse(MembershipPlan plan) {
        return new MembershipPlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getIncludedHoursPerMonth(),
                plan.getOverageDiscount(),
                plan.getMaxActiveBookings());
    }

    public static RoomResponse toResponse(Room room) {
        List<EquipmentResponse> equipment = room.getEquipment().stream()
                .sorted(Comparator.comparing(Equipment::getName))
                .map(CatalogMapper::toResponse)
                .toList();
        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getType(),
                room.getCapacity(),
                room.getHourlyRate(),
                room.isActive(),
                room.getLocation().getId(),
                room.getLocation().getName(),
                equipment);
    }
}
