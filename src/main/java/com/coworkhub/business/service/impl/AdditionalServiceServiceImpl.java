package com.coworkhub.business.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.exception.DuplicateResourceException;
import com.coworkhub.business.exception.ResourceInUseException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.CatalogMapper;
import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingItemRepository;

@Service
@Transactional(readOnly = true)
public class AdditionalServiceServiceImpl implements AdditionalServiceService {

    private final AdditionalServiceRepository serviceRepository;
    private final BookingItemRepository bookingItemRepository;

    public AdditionalServiceServiceImpl(AdditionalServiceRepository serviceRepository,
                                        BookingItemRepository bookingItemRepository) {
        this.serviceRepository = serviceRepository;
        this.bookingItemRepository = bookingItemRepository;
    }

    @Override
    public List<AdditionalServiceResponse> findAll() {
        return serviceRepository.findAllByOrderByNameAsc().stream()
                .map(CatalogMapper::toResponse)
                .toList();
    }

    @Override
    public AdditionalServiceResponse findById(Long id) {
        return CatalogMapper.toResponse(getService(id));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse create(AdditionalServiceRequest request) {
        String name = request.nombre().trim();
        if (serviceRepository.existsByNameIgnoreCase(name)) {
            throw duplicated(name);
        }
        return CatalogMapper.toResponse(serviceRepository.save(new AdditionalService(name, request.precioUnitario())));
    }

    /**
     * Cambiar el precio no afecta a las reservas existentes: cada detalle guarda el precio
     * vigente cuando se agregó (appliedUnitPrice, RN-07).
     */
    @Override
    @Transactional
    public AdditionalServiceResponse update(Long id, AdditionalServiceRequest request) {
        AdditionalService service = getService(id);
        String name = request.nombre().trim();
        if (serviceRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicated(name);
        }
        service.setName(name);
        service.setUnitPrice(request.precioUnitario());
        return CatalogMapper.toResponse(service);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        AdditionalService service = getService(id);
        if (bookingItemRepository.existsByServiceId(id)) {
            throw new ResourceInUseException("No se puede eliminar el servicio '" + service.getName() + "' porque se usa en reservas");
        }
        serviceRepository.delete(service);
    }

    private AdditionalService getService(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El servicio adicional", id));
    }

    private static DuplicateResourceException duplicated(String name) {
        return new DuplicateResourceException("Ya existe un servicio adicional llamado '" + name + "'");
    }
}
