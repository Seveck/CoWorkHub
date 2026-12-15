package com.coworkhub.business.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.LocationRequest;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.exception.ResourceInUseException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.CatalogMapper;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;

@Service
@Transactional(readOnly = true)
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    public LocationServiceImpl(LocationRepository locationRepository, RoomRepository roomRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public List<LocationResponse> findAll() {
        return locationRepository.findAllByOrderByNameAsc().stream()
                .map(CatalogMapper::toResponse)
                .toList();
    }

    @Override
    public LocationResponse findById(Long id) {
        return CatalogMapper.toResponse(getLocation(id));
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {
        Location location = new Location(
                request.nombre().trim(),
                request.ciudad().trim(),
                request.direccion().trim(),
                request.horaApertura(),
                request.horaCierre());
        return CatalogMapper.toResponse(locationRepository.save(location));
    }

    @Override
    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = getLocation(id);
        location.setName(request.nombre().trim());
        location.setCity(request.ciudad().trim());
        location.setAddress(request.direccion().trim());
        location.setOpeningTime(request.horaApertura());
        location.setClosingTime(request.horaCierre());
        return CatalogMapper.toResponse(location);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Location location = getLocation(id);
        if (roomRepository.existsByLocationId(id)) {
            throw new ResourceInUseException("No se puede eliminar la sede '" + location.getName() + "' porque tiene salas");
        }
        locationRepository.delete(location);
    }

    private Location getLocation(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La sede", id));
    }
}
