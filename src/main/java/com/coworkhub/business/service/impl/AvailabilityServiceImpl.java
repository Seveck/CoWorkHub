package com.coworkhub.business.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.AvailabilityRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.BusinessRule;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.CatalogMapper;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;

@Service
@Transactional(readOnly = true)
public class AvailabilityServiceImpl implements AvailabilityService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    public AvailabilityServiceImpl(LocationRepository locationRepository, RoomRepository roomRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public List<RoomResponse> findAvailableRooms(AvailabilityRequest request) {
        Location location = locationRepository.findById(request.sedeId())
                .orElseThrow(() -> new ResourceNotFoundException("La sede", request.sedeId()));

        if (request.horaInicio().isBefore(location.getOpeningTime())
                || request.horaFin().isAfter(location.getClosingTime())) {
            throw new BusinessRuleException(BusinessRule.RN_03,
                    "El rango pedido está fuera del horario de la sede (" + location.getOpeningTime()
                            + " a " + location.getClosingTime() + ")");
        }

        LocalDateTime start = request.fecha().atTime(request.horaInicio());
        LocalDateTime end = request.fecha().atTime(request.horaFin());
        Set<Long> requiredEquipment = request.equipamientoIdsOrEmpty();

        return roomRepository.findAvailable(location.getId(), start, end,
                        request.capacidadMinimaOrDefault(), BookingStatus.ACTIVE)
                .stream()
                .filter(room -> hasAllEquipment(room, requiredEquipment))
                .map(CatalogMapper::toResponse)
                .toList();
    }

    private static boolean hasAllEquipment(Room room, Set<Long> requiredEquipment) {
        if (requiredEquipment.isEmpty()) {
            return true;
        }
        Set<Long> roomEquipment = room.getEquipment().stream()
                .map(Equipment::getId)
                .collect(Collectors.toSet());
        return roomEquipment.containsAll(requiredEquipment);
    }
}
