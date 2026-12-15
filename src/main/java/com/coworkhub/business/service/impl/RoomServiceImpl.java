package com.coworkhub.business.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.DuplicateResourceException;
import com.coworkhub.business.exception.ResourceInUseException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.CatalogMapper;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;

@Service
@Transactional(readOnly = true)
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;

    public RoomServiceImpl(RoomRepository roomRepository,
                           LocationRepository locationRepository,
                           EquipmentRepository equipmentRepository,
                           BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.locationRepository = locationRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public List<RoomResponse> findAll() {
        return findAll(null);
    }

    @Override
    public List<RoomResponse> findAll(Long locationId) {
        List<Room> rooms = locationId == null
                ? roomRepository.findAllByOrderByNameAsc()
                : roomRepository.findByLocationIdOrderByNameAsc(locationId);
        return rooms.stream().map(CatalogMapper::toResponse).toList();
    }

    @Override
    public RoomResponse findById(Long id) {
        return roomRepository.findWithDetailsById(id)
                .map(CatalogMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("La sala", id));
    }

    @Override
    @Transactional
    public RoomResponse create(RoomRequest request) {
        Location location = getLocation(request.sedeId());
        String name = request.nombre().trim();
        if (roomRepository.existsByLocationIdAndNameIgnoreCase(location.getId(), name)) {
            throw duplicated(name, location);
        }
        Room room = new Room(name, request.tipo(), request.capacidad(), request.tarifaHora(), request.activa(), location);
        room.replaceEquipment(getEquipment(request.equipamientoIdsOrEmpty()));
        return CatalogMapper.toResponse(roomRepository.save(room));
    }

    @Override
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = roomRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La sala", id));
        Location location = getLocation(request.sedeId());
        String name = request.nombre().trim();
        if (roomRepository.existsByLocationIdAndNameIgnoreCaseAndIdNot(location.getId(), name, id)) {
            throw duplicated(name, location);
        }
        room.setName(name);
        room.setType(request.tipo());
        room.setCapacity(request.capacidad());
        room.setHourlyRate(request.tarifaHora());
        room.setActive(request.activa());
        room.setLocation(location);
        room.replaceEquipment(getEquipment(request.equipamientoIdsOrEmpty()));
        return CatalogMapper.toResponse(room);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La sala", id));
        if (bookingRepository.existsByRoomId(id)) {
            throw new ResourceInUseException("No se puede eliminar la sala '" + room.getName() + "' porque tiene reservas");
        }
        roomRepository.delete(room);
    }

    private Location getLocation(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La sede", id));
    }

    /** Busca todos los equipamientos pedidos; si alguno no existe responde 404 indicando cuál. */
    private Set<Equipment> getEquipment(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        Set<Equipment> found = new HashSet<>(equipmentRepository.findAllById(ids));
        Set<Long> foundIds = found.stream().map(Equipment::getId).collect(Collectors.toSet());
        ids.stream()
                .filter(equipmentId -> !foundIds.contains(equipmentId))
                .findFirst()
                .ifPresent(missing -> {
                    throw new ResourceNotFoundException("El equipamiento", missing);
                });
        return found;
    }

    private static DuplicateResourceException duplicated(String name, Location location) {
        return new DuplicateResourceException("Ya existe una sala llamada '" + name + "' en la sede '" + location.getName() + "'");
    }
}
