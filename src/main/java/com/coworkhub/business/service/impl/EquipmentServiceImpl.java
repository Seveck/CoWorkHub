package com.coworkhub.business.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.EquipmentRequest;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.exception.DuplicateResourceException;
import com.coworkhub.business.exception.ResourceInUseException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.CatalogMapper;
import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.RoomRepository;

@Service
@Transactional(readOnly = true)
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final RoomRepository roomRepository;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository, RoomRepository roomRepository) {
        this.equipmentRepository = equipmentRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAllByOrderByNameAsc().stream()
                .map(CatalogMapper::toResponse)
                .toList();
    }

    @Override
    public EquipmentResponse findById(Long id) {
        return CatalogMapper.toResponse(getEquipment(id));
    }

    @Override
    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        String name = request.nombre().trim();
        if (equipmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ya existe un equipamiento llamado '" + name + "'");
        }
        return CatalogMapper.toResponse(equipmentRepository.save(new Equipment(name)));
    }

    @Override
    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest request) {
        Equipment equipment = getEquipment(id);
        String name = request.nombre().trim();
        if (equipmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Ya existe un equipamiento llamado '" + name + "'");
        }
        equipment.setName(name);
        return CatalogMapper.toResponse(equipment);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Equipment equipment = getEquipment(id);
        if (roomRepository.existsByEquipmentId(id)) {
            throw new ResourceInUseException("No se puede eliminar el equipamiento '" + equipment.getName() + "' porque lo usa al menos una sala");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El equipamiento", id));
    }
}
